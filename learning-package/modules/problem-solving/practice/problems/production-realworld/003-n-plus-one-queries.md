# Problem: N+1 Query Optimization (Django/ORM Anti-pattern)

**Real Scenario:** Web request takes 5 seconds due to query multiplication

## Problem Statement

Your e-commerce service has an order listing endpoint:

```java
// Endpoint
@GetMapping("/users/{userId}/orders")
public List<OrderDTO> getUserOrders(@PathVariable String userId) {
    List<Order> orders = orderRepo.findByUserId(userId);  // 1 query
    
    for (Order order : orders) {
        order.setItems(itemRepo.findByOrderId(order.id));  // N queries!
        order.setShipping(shippingRepo.findByOrderId(order.id));  // N more!
    }
    
    return orderMapper.toDTOs(orders);
}

// For user with 1000 orders:
// 1 query (orders) + 1000 (items) + 1000 (shipping) = 2001 queries!
```

**Symptoms:**
- User sees loading spinner for 5-10 seconds
- p99 latency: 8 seconds
- Database CPU: 95%
- Under load: cascading failures

## Constraints

- 1000 orders per user typical (some have 10k+)
- Database: 1000 QPS limit per app
- Each query: 10-50ms
- Expected latency: < 200ms

## Topics It Touches

- Query optimization
- ORM anti-patterns
- Database design
- Batching strategies
- Join operations

## Concepts & Algorithms

- **N+1 Query Problem**: 1 initial query + N follow-up queries
- **Eager Loading**: Fetch related data in single query
- **JOIN operation**: SQL join instead of app-level loop
- **Batching**: Multiple IDs in single WHERE IN clause
- **Caching**: Avoid repeated lookups

## Solution Approach

**Problem Diagnosis:**

```
// Enable query logging
spring.jpa.properties.hibernate.generate_statistics=true

// If you see 2001 SELECT statements, you have N+1 problem
```

**Solution 1: Eager Loading (JPA)**

```java
@Entity
public class Order {
    @OneToMany(fetch = FetchType.EAGER)
    List<Item> items;  // Loaded automatically
}

List<Order> orders = orderRepo.findByUserId(userId);
// Now: 1 query with LEFT OUTER JOIN
// Fetches items + shipping in single query
```

**Caveat:** Eager loading on all relationships creates huge queries

**Solution 2: Explicit JOIN (JPQL)**

```java
@Query("""
    SELECT DISTINCT o FROM Order o 
    LEFT JOIN FETCH o.items i
    LEFT JOIN FETCH o.shipping s
    WHERE o.userId = :userId
    """)
List<Order> findWithDetails(@Param("userId") String userId);
// Single query with JOINs
```

**Solution 3: Batching (Secondary Queries)**

```java
List<Order> orders = orderRepo.findByUserId(userId);  // 1 query

// Get all order IDs
List<String> orderIds = orders.stream()
    .map(Order::getId).collect(Collectors.toList());

// Single query for ALL items
List<Item> items = itemRepo.findByOrderIdIn(orderIds);  // 1 query
Map<String, List<Item>> itemsByOrder = 
    items.stream().collect(groupingBy(Item::getOrderId));

// Map back
orders.forEach(o -> o.setItems(itemsByOrder.get(o.getId())));
```

**Result:** 3 queries instead of 2001

**Solution 4: Graph Query (Projection)**

```java
@Query("""
    SELECT new map(o.id as id, COUNT(i) as itemCount)
    FROM Order o LEFT JOIN o.items i
    WHERE o.userId = :userId
    GROUP BY o.id
    """)
List<Map> getOrderStats(@Param("userId") String userId);
// Fetch only needed fields
```

## Complexity Analysis

| Approach | Queries | Latency | Scalability |
|----------|---------|---------|-------------|
| Naive | O(n) | 5s (1000 queries) | Breaks |
| Eager Load | 1 | 100ms | Good |
| JOIN FETCH | 1 | 120ms | Good |
| Batch | O(1) - 3 | 80ms | Excellent |
| Graph Query | 1 | 50ms | Best |

## Key Insights

- **Identify via query logs**: Enable SQL logging, count SELECT statements
- **Choose based on data shape**: Few items/order → JOIN; many → batch
- **Lazy vs Eager tradeoff**: Eager = fast fetch but big memory; Lazy = N+1 trap
- **Caching layer helps**: Cache item counts, shipping zones

## Common Mistakes

1. Using getOne() instead of findById(): LazyInitializationException later
2. Eager loading too much: 1MB per Order → memory explosion
3. Batch loading incorrectly: Forgetting to map back to original order
4. No query monitoring: N+1 silently grows as feature adds relationships

## Real World Story

- **Airbnb**: Listing search endpoint took 30 seconds on high-volume days
- **Root**: Each listing fetched reviews, photos, host info separately (N+1)
- **Fix**: Batched all relationships per property
- **Result**: 30s → 200ms

## Monitoring/Detection

```java
// Hibernate statistics
StatisticsFactory.getStatistics().getEntityLoadCount(); // All entities
StatisticsFactory.getStatistics().getEntityFetchCount(); // Lazy loads

// Alert if: fetch count >> entity count (sign of N+1)
```

## Follow-up Questions

1. How to detect N+1 at test time (unit tests)?
2. What if relationships have pagination (items: 0-10)?
3. How to handle circular relationships (Order ↔ Item ↔ Promotion)?

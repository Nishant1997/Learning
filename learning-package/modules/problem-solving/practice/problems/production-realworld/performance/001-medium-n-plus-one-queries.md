# Problem: Database Query N+1 Optimization

**Category:** Performance & Optimization | **Difficulty:** Medium

## Real Scenario
Your API endpoint lists products with reviews. Each product fetch also fetches its 100 reviews separately.

```
GET /products
→ 1 query: SELECT all products (1000 results)
→ 1000 queries: SELECT reviews WHERE product_id = ?
= 1001 total queries
```

Result: 10-second response time, database CPU at 95%.

## Problem Statement
Identify the N+1 query pattern and design solutions:
1. **Detect:** How to identify N+1 from logs?
2. **Optimize:** Batch vs JOIN vs caching?
3. **Trade-offs:** Speed vs memory vs complexity?

## Constraints
- 1000 products, 50-200 reviews each
- Response time SLA: < 500ms
- Database: 5000 QPS limit
- Memory: 2GB heap

## Topics It Touches
- Query optimization
- Batch fetching
- JOIN vs app-level aggregation
- Monitoring and detection

## Concepts & Algorithms
- **Batch fetching**: Load all reviews in single query with `WHERE product_id IN (...)`
- **SQL JOIN**: Single query with JOIN
- **Lazy loading detection**: SQL logging shows 1001 SELECT statements
- **Eager loading**: ORM fetches relationships automatically

## Solution Approaches

**Option 1: Batch Fetch (3 queries total)**
```java
// Query 1: fetch all products
List<Product> products = productRepo.findAll();

// Extract IDs
List<Long> productIds = products.stream()
  .map(Product::getId).collect(toList());

// Query 2: fetch all reviews at once
Map<Long, List<Review>> reviewsByProduct = 
  reviewRepo.findByProductIdIn(productIds)
    .stream()
    .collect(groupingBy(Review::getProductId));

// Query 3: map reviews back (application-level join)
products.forEach(p -> 
  p.setReviews(reviewsByProduct.get(p.getId()))
);
```

**Option 2: SQL JOIN (1 query total)**
```sql
SELECT p.*, r.* FROM products p
LEFT OUTER JOIN reviews r ON p.id = r.product_id
```

Problem: Returns redundant product data (if 100 reviews, product data repeated 100x)

**Option 3: Eager Loading (ORM)**
```java
@Entity
public class Product {
  @OneToMany(fetch = FetchType.EAGER)
  List<Review> reviews;
}

List<Product> products = productRepo.findAll();  // Auto-fetches reviews
```

## Complexity Analysis
| Approach | Queries | Latency | Memory |
|----------|---------|---------|--------|
| N+1 Naive | 1001 | 10s | Low |
| Batch | 2-3 | 200ms | Medium |
| SQL JOIN | 1 | 150ms | High* |
| Eager Load | 1 | 150ms | High* |

*High memory due to data duplication in result set

## Detection
```java
// Enable SQL logging
logging.level.org.hibernate.SQL=DEBUG

// If you see 1001 SELECT statements, you have N+1
```

## Follow-up Questions
1. What if reviews need pagination (first 10)?
2. How to cache review counts separately?
3. Monitoring: detect N+1 in production automatically?

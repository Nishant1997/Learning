# GraphQL

---

## 1. What It Is and the Problem It Solves

GraphQL is a **query language for APIs** and a runtime for executing those queries, developed by Facebook (2012, open-sourced 2015).

**The problem it solves — REST's two classic failures:**

**Over-fetching**: REST returns fixed shapes. `GET /users/42` returns all 30 user fields even when the mobile app only needs `name` and `avatar`.

**Under-fetching (N+1 round trips)**: To render a news feed with post + author + comment count, REST needs:
```
GET /feed        → list of post IDs
GET /posts/1     → post detail
GET /users/101   → author
GET /posts/1/comments/count → count
... (N requests for N posts)
```

GraphQL lets the client specify exactly what it needs in a single request:
```graphql
query {
  feed(first: 10) {
    id
    title
    author { name avatar }
    commentCount
  }
}
```

One request. Exactly the fields needed. No over-fetching, no under-fetching.

---

## 2. How It Works

### Core Concepts

```
Schema (SDL — Schema Definition Language)
┌────────────────────────────────────────────┐
│  type Query {                              │  ← Entry points for reads
│    user(id: ID!): User                     │
│    feed(first: Int): [Post!]!              │
│  }                                         │
│                                            │
│  type Mutation {                           │  ← Entry points for writes
│    createPost(input: PostInput!): Post!    │
│  }                                         │
│                                            │
│  type Subscription {                       │  ← Real-time (WebSocket)
│    postAdded: Post!                        │
│  }                                         │
│                                            │
│  type User {                               │  ← Types
│    id: ID!                                 │
│    name: String!                           │
│    email: String                           │  ← nullable = optional
│    posts: [Post!]!                         │
│  }                                         │
│                                            │
│  type Post {                               │
│    id: ID!                                 │
│    title: String!                          │
│    author: User!                           │
│    comments: [Comment!]!                   │
│    commentCount: Int!                      │
│  }                                         │
└────────────────────────────────────────────┘
```

### Query Execution

```
Client Query:                      Resolver Chain:
─────────────                      ──────────────────────────────────────
query {                            Query.user(id: "42")
  user(id: "42") {                   → SELECT * FROM users WHERE id=42
    name                           User.posts(userId: "42")
    posts {                          → SELECT * FROM posts WHERE user_id=42
      title                        Post.comments (per post) ← N+1 PROBLEM
      comments {                     → SELECT * FROM comments WHERE post_id=?
        body
      }
    }
  }
}
```

### The N+1 Problem in GraphQL

If a query fetches 10 posts, and each post resolves its `comments` field independently, that's 10 separate DB queries for comments. This is GraphQL's most critical performance problem.

**Solution: DataLoader (batching and caching)**

```javascript
// DataLoader batches all comment fetches into one query
const commentsLoader = new DataLoader(async (postIds) => {
  // Called ONCE with [postId1, postId2, ...postId10]
  const comments = await db.query(
    'SELECT * FROM comments WHERE post_id = ANY($1)', [postIds]
  );
  // Return in same order as postIds
  return postIds.map(id => comments.filter(c => c.post_id === id));
});

// Each Post resolver calls:
comments: (post) => commentsLoader.load(post.id)
// All 10 loads are batched into one DB call per tick
```

### Variables and Fragments

```graphql
# Variables — never interpolate dynamic values into query strings
query GetUser($userId: ID!, $postsFirst: Int = 5) {
  user(id: $userId) {
    ...UserCore
    posts(first: $postsFirst) { title }
  }
}

fragment UserCore on User {
  id
  name
  avatar
}
```

### Introspection

```graphql
# GraphQL APIs are self-documenting
{ __schema { types { name fields { name type { name } } } } }
```

GraphQL servers expose a complete schema via introspection. Tools like GraphiQL and Apollo Sandbox generate interactive documentation automatically.

---

### Architecture Patterns

### Single GraphQL Endpoint

```
                      ┌────────────────────────────┐
Client ── POST /graphql│   GraphQL Server           │
          { query }   │   ┌──────────────┐          │
                      │   │   Resolvers  │          │
                      │   └──────────────┘          │
                      │         │                   │
                      │   ┌─────┼────────────┐      │
                      │   │     │            │      │
                      │  DB  REST API   gRPC svc    │
                      └────────────────────────────┘
```

### Federation (Schema Stitching at Scale)

Used by large systems (Netflix, Shopify) where different teams own different parts of the schema.

```
           ┌──────────────────────────┐
Client ────▶│   Apollo Router (Gateway) │
           └────────────┬─────────────┘
                        │ Composes sub-graphs
            ┌───────────┼────────────┐
            │           │            │
     ┌──────┴──┐  ┌─────┴───┐  ┌────┴────┐
     │ Users   │  │ Products │  │ Orders  │
     │ subgraph│  │ subgraph │  │ subgraph│
     └─────────┘  └──────────┘  └─────────┘
     (Team A)     (Team B)      (Team C)
```

Each sub-graph owns its types. Federation stitches them into a unified schema. Teams deploy independently.

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **Apollo Server** | Most popular Node.js GraphQL server; Federation, Studio for observability |
| **Apollo Studio / GraphOS** | Schema registry, operations tracking, usage analytics, breaking change detection |
| **AWS AppSync** | Managed GraphQL with DynamoDB/Lambda resolvers; built-in real-time subscriptions |
| **Hasura** | Auto-generate GraphQL from PostgreSQL schema; very fast for CRUD-heavy apps |
| **GraphQL Yoga** | Lightweight server (Cloudflare Workers, Edge compatible) |
| **Netflix DGS (Java)** | Netflix's OSS GraphQL framework for Spring Boot |
| **Spring for GraphQL** | Official Spring Boot integration (since Spring Boot 2.7) |
| **Strawberry / Ariadne** | Python GraphQL libraries |

---

## 4. How to Build From Scratch

### Spring Boot + GraphQL (Java)

```java
// Schema: src/main/resources/graphql/schema.graphqls
// type Query { user(id: ID!): User }
// type User { id: ID!, name: String!, email: String }

@Controller
public class UserController {

    private final UserRepository userRepo;

    @QueryMapping
    public User user(@Argument Long id) {
        return userRepo.findById(id).orElseThrow();
    }

    @MutationMapping
    public User createUser(@Argument @Valid CreateUserInput input) {
        return userRepo.save(new User(input.name(), input.email()));
    }

    // DataLoader for N+1 prevention
    @BatchMapping
    public Map<User, List<Post>> posts(List<User> users) {
        List<Long> userIds = users.stream().map(User::getId).toList();
        Map<Long, List<Post>> postsByUserId = postRepo.findByUserIdIn(userIds)
            .stream().collect(Collectors.groupingBy(Post::getUserId));
        return users.stream().collect(Collectors.toMap(
            u -> u,
            u -> postsByUserId.getOrDefault(u.getId(), List.of())
        ));
    }
}
```

### Depth Limiting and Query Complexity (Security)

```java
// Without limits, malicious clients can send deeply nested queries:
// { user { posts { comments { author { posts { comments { ... } } } } } } }
// This causes exponential DB load.

// In Apollo Server:
const server = new ApolloServer({
  schema,
  plugins: [
    ApolloServerPluginUsageReporting(),
  ],
  validationRules: [
    depthLimit(5),                      // Max 5 levels of nesting
    createComplexityLimitRule(1000),    // Max complexity score per query
  ],
});
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **N+1 queries** | Each resolver independently fetches data | DataLoader for batching; eager loading at resolver level |
| **Introspection abuse** | Attackers use introspection to map entire schema | Disable introspection in production (keep for dev/staging) |
| **Deeply nested queries (DoS)** | `{ a { b { c { d { ... infinite } } } } }` exhausts server | Depth limiting, query complexity analysis |
| **Large field selection (over-fetching)** | Client selects every field on every type | Complexity limits; persisted queries (allowlist in production) |
| **Caching difficulty** | POST by default, variable query bodies — HTTP caching doesn't work natively | Persisted queries (query → hash); `@cacheControl` directive; CDN caching on hash |
| **Breaking schema changes** | Remove/rename field → all clients break | Apollo Studio breaking change detection; use `@deprecated` before removing fields |
| **Authorization per field** | Field-level auth complex with resolvers | Schema directives (`@auth`); resolver-level guards; avoid leaking fields in schema |
| **Over-exposure of schema** | Internal IDs, admin fields visible to all clients | Schema stitching; separate schemas per audience; field-level deprecation/removal |

---

## 6. Interview Tradeoff Q&A

**Q: When would you choose GraphQL over REST?**
> GraphQL wins when: (1) multiple clients (web/mobile/TV) have very different data needs from the same API; (2) the UI is data-hungry and REST would require many round trips; (3) the domain naturally forms a graph (social network, product catalog with categories/reviews/inventory). REST wins when: (1) simple CRUD with known, stable request/response shapes; (2) HTTP caching is critical (REST GET is naturally cacheable); (3) public API consumed by unknown third-party clients who prefer simple, documented URLs; (4) team is small and GraphQL tooling overhead isn't justified.

**Q: How does GraphQL handle the N+1 problem?**
> By default, GraphQL's resolver-per-field model causes N+1: fetching 10 posts triggers up to 10 separate user queries and 10 comment queries. DataLoader solves this with batching and caching within a request: instead of immediately executing each `.load(id)`, DataLoader collects all IDs in a single execution tick, then issues one batched query for all of them. Spring Boot's `@BatchMapping` annotation is the idiomatic Java solution — it receives all parent objects at once and resolves their children in bulk.

**Q: How do you cache GraphQL responses?**
> Native HTTP caching doesn't work well because GraphQL uses POST by default, and every query has a unique body. Solutions: (1) **Automatic Persisted Queries (APQ)**: client sends query hash first; if cache miss, sends full query; server caches by hash → allows GET requests that CDNs can cache; (2) **Apollo Client in-memory cache**: normalizes response by ID, field-level caching with TTL; (3) **`@cacheControl` directive on schema fields**: signals CDN/proxy how long specific fields can be cached; (4) **dataloader-level caching**: per-request deduplication.

**Q: What is GraphQL Federation and why does it matter at scale?**
> In large organizations, one monolithic GraphQL schema becomes a bottleneck — every team modifies the same schema file under the same deployment. Federation allows each team to own a sub-graph (a partial schema covering their domain). The Apollo Router stitches sub-graphs into a unified schema at query time by distributing execution across sub-graphs. Teams deploy independently, own their types end-to-end, and the gateway composes results transparently.

---

## 7. When NOT to Use GraphQL

- **Simple CRUD APIs with stable shapes**: over-engineering. REST with proper OpenAPI spec is easier to build, cache, and consume.
- **Public third-party developer APIs**: developers expect REST conventions (predictable URLs, standard docs). GraphQL's query language has a learning curve.
- **File upload/download**: GraphQL is not designed for binary data. Use REST pre-signed URL pattern for large files.
- **Heavily cached resources**: static content, product listings — REST GET with HTTP cache headers + CDN is far simpler and more performant.
- **Ops-heavy environments**: every GraphQL query is unique — traditional APM tools (Datadog, New Relic) struggle with operation naming without GraphQL-aware instrumentation. Add this cost to your decision.

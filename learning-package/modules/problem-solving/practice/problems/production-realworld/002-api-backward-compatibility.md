# Problem: API Backward Compatibility with Field Addition

**Real Scenario:** Adding new field to JSON response breaks old clients

## Problem Statement

Your service has 2 million API clients in production:
- 70% on API v1: `GET /users/{id}` returns `{id, name, email}`
- 30% on newer client libraries awaiting v2 release

You need to add a new field: `role` (user's permission level).

What happens if you blindly add it?

```
// v1 expects:
{id: 123, name: "Alice", email: "alice@example.com"}

// Your service returns:
{id: 123, name: "Alice", email: "alice@example.com", role: "admin"}

// Old client deserialization:
ObjectMapper mapper = new ObjectMapper();
mapper.setSerializationInclusion(Include.NON_NULL);
User user = mapper.readValue(json, User.class);
// Error: Unknown property 'role' (Jackson default: fail on unknown)
```

**Result:**
- 70% of requests fail with error
- Services calling this endpoint crash
-30 minute outage, $50k revenue loss

Design a strategy to add the new field safely.

## Constraints

- Can't break existing clients
- Can't force all clients to update immediately
- 30-day migration window acceptable
- Zero downtime required

## Topics It Touches

- API versioning strategies
- JSON deserialization settings
- Client compatibility
- Semantic versioning
- Deprecation policies

## Concepts & Algorithms

- **Jackson Deserialization Config**: `FAIL_ON_UNKNOWN_PROPERTIES` flag
- **Feature Flags**: Roll out selectively
- **Content Negotiation**: Route based on Accept header
- **Graceful Degradation**: Client handles missing fields
- **Contract Testing**: Validate compatibility

## Solution Approach

**Step 1: Server-side: Configure to accept unknown fields (JSON side)**

```java
ObjectMapper mapper = new ObjectMapper();
mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
// Old: fails on 'role'
// New: ignores 'role' if client sends it
```

**Step 2: Deploy new field gradually**

```
Phase 1 (Week 1): Add 'role' field, default to null
  - Old clients: ignore role field (with config above)
  - New clients: see nullable role

Phase 2 (Week 2-3): Monitor errors, educate clients
  - Publish migration guide
  - Feature flag: gradually enable role for % of requests

Phase 3 (Week 4): Require new client
  - Deprecate v1 endpoint
  - Redirect to v2
```

**Step 3: Client-side: Handle optional fields**

```java
public class User {
    int id;
    String name;
    String email;
    @JsonProperty(defaultValue = "USER")
    String role;  // Defaults to "USER" if missing
}
```

**Better: Use separate endpoints**

```
GET /v1/users/{id}
  → {id, name, email}  (old clients)

GET /v2/users/{id}
  → {id, name, email, role}  (new clients)
```

## Complexity Analysis

| Approach | Client Breakage | Effort | Timeline |
|----------|-----------------|--------|----------|
| Blind add | 100% | Low | Real Risk |
| Optional field | 0% | Medium | 1-4 weeks |
| Parallel versions | 0% | High | 1-2 weeks |
| Feature flag | 5% | High | Gradual |

## Key Insights

- **Backward compatibility critical**: Millions of client versions
- **Jackson config crucial**: Controls deserialization failure mode
- **Deprecation policy needed**: Clear timeline for old clients
- **Monitoring essential**: Detect old clients still calling v1

## Common Mistakes

1. Adding required field: 70% clients break immediately
2. No rollout plan: Deploying to 100% causes cascading failures
3. Assuming all clients can update: Some are embedded/legacy
4. No feature flag: Can't quickly roll back if issues arise

## Real World Story

- **Twitter API**: Breaking change in 2012 when adding `entities` field
- **Impact**: 3rd-party apps broke, millions of users affected
- **Fix**: Now maintains multiple API versions (v1.1, v2, etc.)

## Follow-up Questions

1. How to monitor percentage of old clients still using v1?
2. Design automated compatibility testing for clients?
3. What if new field requires database join (performance)?
4. How to handle removal of deprecated fields (sunset)?

# Security and AuthN/AuthZ — Training

## What Is This

Spring Security is a framework that enforces authentication (who you are) and authorization (what you can do) across HTTP requests and method calls via a filter chain and AOP proxy respectively. In modern Spring Boot applications it integrates with OAuth2/JWT via the resource server starter — your service validates access tokens issued by an external Identity Provider.

---

## Where and Why to Use

| Situation | Use |
|---|---|
| Protect HTTP endpoints (auth required) | Security filter chain + `SecurityConfig` |
| Role-based access to specific endpoints | `hasRole` / `hasAuthority` in `securityFilterChain` |
| Method-level granular access checks | `@PreAuthorize` with SpEL |
| JWT/OAuth2 token validation | `spring-boot-starter-oauth2-resource-server` |
| Row-level security (user owns resource) | `@PreAuthorize` with argument expressions or `PermissionEvaluator` |
| Testing secured endpoints | `spring-security-test` with `@WithMockUser` or `.with(jwt())` |

---

## Syntax at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@EnableWebSecurity` | Activates Spring Security (auto in Boot) |
| `@EnableMethodSecurity` | Activates `@PreAuthorize`, `@PostAuthorize`, `@Secured` |
| `SecurityFilterChain` | Bean that configures the HTTP security rules |
| `@PreAuthorize("expr")` | Evaluates SpEL before method executes |
| `@PostAuthorize("expr")` | Evaluates SpEL after method returns (can inspect return value) |
| `hasRole('X')` | SpEL: checks for `ROLE_X` authority |
| `hasAuthority('X')` | SpEL: checks exact authority string |
| `authentication.name` | SpEL: current principal's name |
| `@WithMockUser` | Test annotation: injects a mock `Authentication` |
| `SecurityContextHolder` | Thread-local holder of current `Authentication` |
| `JwtAuthenticationToken` | Authentication object for JWT flows |
| `PermissionEvaluator` | Interface for custom `hasPermission(...)` expressions |

---

## Code Examples

### A. Basic security configuration with JWT
```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health").permitAll()
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
            .csrf(AbstractHttpConfigurer::disable)  // stateless API — no CSRF needed
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .build();
    }
}
```

### B. Method-level authorization
```java
@Service
public class OrderService {

    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public List<Order> getOrdersForCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    @PreAuthorize("hasAuthority('SCOPE_orders:write')")
    public Order createOrder(CreateOrderRequest request) { ... }
}
```

### C. Extracting the current user from JWT claims
```java
@RestController
public class OrderController {

    @GetMapping("/api/orders/mine")
    public List<OrderResponse> getMyOrders(
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        return orderService.getOrdersForCustomer(userId);
    }
}
```

### D. Testing a secured endpoint
```java
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Test
    void getMyOrders_withValidJwt_returns200() throws Exception {
        mockMvc.perform(get("/api/orders/mine")
                .with(jwt().jwt(j -> j.subject("user-42"))))
            .andExpect(status().isOk());
    }

    @Test
    void getMyOrders_withoutJwt_returns401() throws Exception {
        mockMvc.perform(get("/api/orders/mine"))
            .andExpect(status().isUnauthorized());
    }
}
```

---

## Problems It Solves

1. **Unauthenticated access** — without the filter chain, any caller can invoke any endpoint. Spring Security blocks unauthenticated requests before they reach controllers.
2. **Privilege escalation** — without method-level checks, any authenticated user could call admin operations. `@PreAuthorize` prevents this.
3. **Token replay / expired tokens** — `oauth2-resource-server` validates signature, expiry, issuer, and audience on every request automatically.
4. **Insecure direct object reference** — without owner-checks, user A can access user B's data by guessing an ID. `@PreAuthorize("#ownerId == authentication.name")` enforces ownership.
5. **Security scattered in controllers** — without centralised configuration, each controller manually checks authentication. Spring Security centralises this in one `SecurityFilterChain`.

---

## Methods and APIs

**SecurityContextHolder**
- `getContext().getAuthentication()` — current principal
- `getContext().getAuthentication().getName()` — principal name
- `clearContext()` — clear after async tasks

**JwtAuthenticationToken (for OAuth2 JWT flows)**
- `getToken()` → `Jwt` — access the raw token
- `Jwt.getSubject()` — subject claim (`sub`)
- `Jwt.getClaimAsString("customClaim")` — any claim
- `Jwt.getExpiresAt()` — expiry

**HttpSecurity (in SecurityFilterChain builder)**
- `.authorizeHttpRequests(auth -> auth.requestMatchers("/path").hasRole("X"))`
- `.oauth2ResourceServer(o -> o.jwt(...))`
- `.csrf(AbstractHttpConfigurer::disable)` — for stateless APIs
- `.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`

---

## Best Practices

1. **Stateless APIs should disable CSRF** — CSRF protection is for browser-cookie sessions; JWT APIs send tokens in headers so CSRF is not applicable.
2. **Never log tokens or credentials** — add an MDC filter that redacts `Authorization` header values. One log line with a token is a standing security incident.
3. **Test both allow and deny paths** — every secured endpoint should have a test for the happy path (token present, correct role) and reject path (no token = 401, wrong role = 403).
4. **Use `@EnableMethodSecurity` not legacy `@EnableGlobalMethodSecurity`** — the modern annotation activates the correct AOP configuration.
5. **Keep authorities low-cardinality** — thousands of fine-grained permissions in a JWT claim bloat token size. Use coarse roles in the token and fine-grained checks in `PermissionEvaluator`.

---

## Gotchas and Pitfalls

1. **`@PreAuthorize` bypassed by same-class calls** — `this.securedMethod()` skips the CGLIB proxy. Inject the bean to trigger the proxy.
2. **`@EnableMethodSecurity` missing** — method security annotations are silently ignored. Always pair with this annotation in the config class.
3. **`hasRole('ADMIN')` vs `hasAuthority('ROLE_ADMIN')`** — `hasRole` auto-prepends `ROLE_`; mixing them with inconsistent authority naming causes always-deny bugs.
4. **JWK cache staleness** — default 5-minute JWK cache means key rotation causes 401s for up to 5 minutes. Configure `NimbusJwtDecoder` with a custom `JWKSource` that handles `kid` misses gracefully.
5. **`SecurityContextHolder` in async threads** — the default `MODE_THREADLOCAL` strategy loses the context in `@Async` methods. Switch to `MODE_INHERITABLETHREADLOCAL` or propagate manually.

---

## Recall Drills

1. Write a `SecurityFilterChain` bean that allows `/actuator/health` and requires JWT for everything else.
2. Write a `@PreAuthorize` expression that allows admins or the resource owner.
3. Explain why CSRF should be disabled for a stateless JWT API.
4. Explain the JWK rotation problem and how `NimbusJwtDecoder` handles it.
5. Write a `@WebMvcTest` that tests both the 200 and 401 paths.

---

## References

- Spring Security Reference: https://docs.spring.io/spring-security/reference/index.html
- OAuth2 Resource Server: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/index.html
- Spring Security Test: https://docs.spring.io/spring-security/reference/servlet/test/method.html

# Security and AuthN/AuthZ — Production Issues

---

## Issue Type 1: Intermittent 401 Errors After Token Works

**Symptoms:** A valid JWT suddenly causes 401 errors. Error is intermittent — works for some requests, fails for others. Started after a key rotation by the IdP.

**How to Identify:**
- Log the `kid` (key ID) claim from the JWT header and compare it to keys in the JWK set your service loaded.
- Check if the new `kid` is absent from the cached JWK set.
- Spring Security's `NimbusJwtDecoder` logs `LinkedHashMap` on decode failure — enable `DEBUG` on `org.springframework.security`.

**Debug Steps:**
1. Enable `logging.level.org.springframework.security=DEBUG`.
2. Decode the failing JWT (jwt.io) and note the `kid` in the header.
3. Fetch `<issuer-uri>/.well-known/jwks.json` and check if that `kid` is present.
4. Check how often your JWK cache refreshes: if the issuer rotated but your cache hasn't refreshed, new tokens fail.

**Fix / Mitigation:**
```java
// Spring's NimbusJwtDecoder handles kid-miss refresh automatically
// when configured with jwk-set-uri (NOT a static public key)
@Bean
public JwtDecoder jwtDecoder() {
    NimbusJwtDecoder decoder = NimbusJwtDecoder
        .withJwkSetUri("https://idp.example.com/.well-known/jwks.json")
        .jwsAlgorithm(SignatureAlgorithm.RS256)
        .build();
    // Optionally add custom validators
    decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("https://idp.example.com"));
    return decoder;
}
```
```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://idp.example.com  # auto-discovers jwks_uri; handles rotation
          # do NOT use: public-key-location (static key — can't handle rotation)
```

---

## Issue Type 2: 403 Forbidden — User Has the Right Role But Still Denied

**Symptoms:** An authenticated user with the expected role receives 403. Works in test, fails in production. Or works for one user but not another with the same role.

**How to Identify:**
- Log the active authorities: `SecurityContextHolder.getContext().getAuthentication().getAuthorities()`.
- Check if `hasRole('ADMIN')` is used but the JWT grant is `ROLE_ADMIN` or `admin` (case / prefix mismatch).
- Check if `@EnableMethodSecurity` is actually on a `@Configuration` class that Spring processes.

**Debug Steps:**
1. Add a debug endpoint (dev/staging only): return `authentication.getAuthorities()` to inspect what authorities the token grants.
2. Check role prefix: `hasRole('ADMIN')` expects authority `ROLE_ADMIN`. If JWT grants `admin`, use `hasAuthority('admin')`.
3. Check if the SpEL expression references a method parameter: `#id == authentication.name` — is `#id` a real parameter name matching the argument?

**Fix / Mitigation:**
```java
// Mismatch: JWT grants "orders:write" (no ROLE_ prefix)
// WRONG:
@PreAuthorize("hasRole('orders:write')")  // looks for ROLE_orders:write — never matches
// CORRECT:
@PreAuthorize("hasAuthority('orders:write')")

// Add a JwtAuthenticationConverter to map custom claims to authorities
@Bean
public JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtGrantedAuthoritiesConverter converter = new JwtGrantedAuthoritiesConverter();
    converter.setAuthoritiesClaimName("permissions");  // map a custom claim
    converter.setAuthorityPrefix("");                  // no ROLE_ prefix
    JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
    jwtConverter.setJwtGrantedAuthoritiesConverter(converter);
    return jwtConverter;
}
```

---

## Issue Type 3: @PreAuthorize Silently Not Enforced

**Symptoms:** A method annotated with `@PreAuthorize` is accessible by users who should not have access. No security exception is thrown. All callers can invoke the method regardless of role.

**How to Identify:**
- Check if `@EnableMethodSecurity` is present in a `@Configuration` class.
- Check if the call is `this.securedMethod()` from within the same bean (proxy bypass).
- Check if the class is `final` (CGLIB cannot proxy it).
- Check if the method is `private` or package-private.

**Debug Steps:**
1. Inspect the bean in `/actuator/beans` — if the bean class name does NOT contain `$$SpringCGLIB$$`, it is NOT proxied.
2. Add a test: call the method without authentication and expect `AccessDeniedException`.
3. Search for any `@EnableGlobalMethodSecurity(prePostEnabled=true)` — this is the legacy annotation and may conflict.

**Fix / Mitigation:**
```java
// Missing @EnableMethodSecurity — most common root cause
@Configuration
@EnableMethodSecurity  // required
public class SecurityConfig { ... }

// Proxy bypass: self-invocation
@Service
public class ReportService {
    // BAD: this.generate() skips the proxy
    public void scheduleReport() { this.generate(); }

    @PreAuthorize("hasRole('REPORT_ADMIN')")
    public void generate() { ... }
}

// Fix: inject the bean into itself (Spring handles circular self injection)
@Service
public class ReportService {
    @Lazy private final ReportService self;  // Spring injects the proxy
    public void scheduleReport() { self.generate(); }
    @PreAuthorize("hasRole('REPORT_ADMIN')")
    public void generate() { ... }
}
```

---

## Issue Type 4: PII / Tokens Leaking Into Logs

**Symptoms:** Security audit finds tokens, passwords, or user PII in log files. Logs are shipped to Splunk/Datadog where they are accessible to a wide team. A credential in logs leads to an account compromise.

**How to Identify:**
- Grep log files or search in the log aggregation platform for: `Authorization`, `password`, `token`, `ssn`, `email`, `Bearer`.
- Check MDC: sometimes a full request is logged as a single string including headers.
- Check `DEBUG` spring security logs — they may log request details including auth headers.

**Debug Steps:**
1. Never run `logging.level.org.springframework.security=DEBUG` in production.
2. Grep log pipeline configs for `$.headers.Authorization` or `$.body.password` fields being forwarded.
3. Check any `@ExceptionHandler` that logs `ex.getMessage()` — the message may contain request data.

**Fix / Mitigation:**
```java
// MDC filter that redacts Authorization header
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Set<String> SENSITIVE_HEADERS =
        Set.of("authorization", "x-api-key", "cookie");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String requestId = Optional.ofNullable(request.getHeader("X-Request-Id"))
            .orElse(UUID.randomUUID().toString());
        MDC.put("requestId", requestId);
        MDC.put("endpoint", request.getMethod() + " " + request.getRequestURI());
        // Log auth as: "REDACTED" — never the value
        MDC.put("hasAuth", String.valueOf(request.getHeader("Authorization") != null));
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }
}
```
```yaml
logging:
  level:
    org.springframework.security: WARN  # never DEBUG in production
```

---

## Issue Type 5: CORS Errors in Production

**Symptoms:** Browser clients receive `Access-Control-Allow-Origin` errors. API works via curl/Postman but fails in the browser. A new frontend domain was deployed and auth stopped working.

**How to Identify:**
- Browser console shows: `CORS policy: No 'Access-Control-Allow-Origin' header is present`.
- The request is a preflight `OPTIONS` — check if it returns `200` with correct CORS headers.
- Check if Spring Security is rejecting the preflight before the CORS handler runs.

**Debug Steps:**
1. Confirm Spring Security permits `OPTIONS` requests: security config must call `.cors(Customizer.withDefaults())`.
2. Confirm the origin is listed in `CorsConfiguration.getAllowedOrigins()`.
3. Check if the origin uses `https` in production but the allowed origins list only has `http`.

**Fix / Mitigation:**
```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .cors(Customizer.withDefaults())  // delegate to the CorsConfigurationSource bean
        .csrf(AbstractHttpConfigurer::disable)
        .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
        .build();
}

@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of(
        "https://app.example.com",
        "https://admin.example.com"
    ));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Request-Id"));
    config.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}
```

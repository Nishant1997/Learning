# Security and AuthN/AuthZ — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: basic security concepts, annotation awareness, filter chain basics.*

**Q1. What is the difference between Authentication and Authorization?**
> Authentication answers "who are you?" — verifying identity via credentials or tokens. Authorization answers "what are you allowed to do?" — checking whether the authenticated principal has permission for the requested action.

**Q2. What does `@PreAuthorize` do?**
> It is a method-level annotation that evaluates a SpEL expression before the method executes. If the expression returns false, Spring throws `AccessDeniedException`. Example: `@PreAuthorize("hasRole('ADMIN')")` blocks non-admin users before the method body runs.

**Q3. What is the Spring Security filter chain?**
> It is an ordered list of servlet filters applied to every incoming request. Each filter handles a specific concern: CSRF protection, session management, JWT token parsing, authentication, authorization. Requests travel the chain in order; a filter can reject the request or pass it to the next filter.

**Q4. What is `SecurityContext` and how is it populated?**
> `SecurityContext` holds the current authenticated principal for the duration of a request, stored in `SecurityContextHolder` (thread-local by default). An authentication filter parses the token or session, creates an `Authentication` object, and stores it in the context so controllers and services can access the current user.

**Q5. What does `@EnableMethodSecurity` do?**
> It activates Spring Security's method-level authorization annotations: `@PreAuthorize`, `@PostAuthorize`, `@Secured`. Without it, those annotations are present but ignored.

---

## Level 2: Mid-Level (2–5 years)
*Tests: JWT setup, role vs authority, testing security, PII hygiene.*

**Q1. How do you configure JWT-based authentication in a Spring Boot REST API?**
> Add `spring-boot-starter-oauth2-resource-server`. In `SecurityConfig`, configure `.oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))`. Set `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` or `issuer-uri`. Spring automatically fetches the JWK set, validates token signatures, and populates `SecurityContext` with a `JwtAuthenticationToken`.

**Q2. What is the difference between `hasRole('ADMIN')` and `hasAuthority('ROLE_ADMIN')`?**
> `hasRole('ADMIN')` auto-prepends `ROLE_` and checks for `ROLE_ADMIN`. `hasAuthority('ROLE_ADMIN')` checks the exact authority string. They evaluate the same thing by default. `hasAuthority` is more explicit when you use non-role-based authorities (e.g. `SCOPE_read:orders` from OAuth2 scopes).

**Q3. How do you extract the current user's identity inside a `@Service` method?**
> Inject `Authentication` directly as a method parameter (Spring MVC injects it from `SecurityContext`), or call `SecurityContextHolder.getContext().getAuthentication().getName()`. For JWT tokens, cast to `JwtAuthenticationToken` and call `getToken()` to access claims.

**Q4. How do you test a secured endpoint in `@WebMvcTest`?**
> Add `spring-security-test`. Use `@WithMockUser(roles = "ADMIN")` to inject a test principal, or `mockMvc.perform(get("/...").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))` for JWT flows. Test both the allow path and the deny path (expect `403`).

**Q5. What are the risks of logging sensitive authentication data?**
> Tokens, passwords, and PII in logs are a standing data breach — logs are stored longer than sessions, shipped to log aggregators, and screen-shared. Redact tokens (log only prefix + `***`), never log raw credentials, and add CI scans for known sensitive field patterns.

---

## Level 3: Senior (5–8 years)
*Tests: key rotation, JWT validation edge cases, resource-level AuthZ, proxy-level bypass.*

**Q1. Your API returns 401s intermittently every 4 hours. What is happening and how do you diagnose?**
> The JWK set has been rotated — the signing key IDs in new tokens no longer match cached JWKs. Diagnosis: log token `kid` (key ID) claims and compare to the JWK set your service loaded at startup. Fix: ensure the JWK client can refresh when it encounters an unknown `kid`. `NimbusJwtDecoder` does this automatically if configured with `jwk-set-uri` (not a static key).

**Q2. How do you implement row-level security (users can only access their own data)?**
> Use `@PreAuthorize("hasRole('ADMIN') or #ownerId == authentication.name")` on the service method, passing the resource owner's ID as a parameter. For more complex rules, implement `PermissionEvaluator` and use `@PreAuthorize("hasPermission(#resourceId, 'Order', 'read')")`. Never rely solely on filtering at the controller layer; enforce at the service boundary.

**Q3. Explain the full JWT decode, validate, and SecurityContext population chain in Spring Security.**
> 1. Request arrives with `Authorization: Bearer <token>`. 2. `BearerTokenAuthenticationFilter` extracts the token. 3. `JwtAuthenticationProvider` calls `JwtDecoder.decode()` — validates signature, expiry, issuer, audience, and custom validators. 4. On success, a `JwtAuthenticationToken` is created with claims as authorities. 5. Stored in `SecurityContextHolder`. 6. Accessible via `Authentication` parameter or `SecurityContextHolder`.

**Q4. How does `@PreAuthorize` actually work at the proxy level? When does it not work?**
> `@EnableMethodSecurity` registers a Spring AOP proxy around all beans with method security annotations. When you call a secured method, the proxy intercepts and evaluates the SpEL expression. The proxy is CGLIB-based. Methods called internally (same-bean calls) bypass the proxy — `this.securedMethod()` inside the same class skips the security check entirely.

---

## Level 4: Staff / Principal (8+ years)
*Tests: multi-tenant auth, PII data security posture, incident design.*

**Q1. Design a multi-tenant authorization model where each tenant has its own roles and policies.**
> Store tenant ID in the JWT (`tenantId` claim). Resolve a `TenantContext` from the JWT and set it as a thread-local. Custom `PermissionEvaluator` checks both the user's role within the tenant AND that the tenant context matches the resource's `tenantId`. Use per-tenant roles — global `ROLE_ADMIN` should not exist; instead `tenant123::ADMIN`. Enforce tenant isolation at the data layer too (row-level policy or separate schemas).

**Q2. Your service handles PII. Walk through the complete security design.**
> Authentication: OAuth2 JWT with issuer + audience validation. Authorization: `@PreAuthorize` for role checks, `PermissionEvaluator` for owner-level checks. At-rest encryption: JPA column encryption for sensitive fields. In-transit: TLS 1.3 enforced at load balancer. Logging: MDC-based redaction filter strips PII field names before log shipment. Audit log: append-only event store recording every access decision with `requestId`, `subject`, `resource`, `decision`. Incident runbook: includes token revocation and re-issue steps.

---

## Level 5: Distinguished Engineer
*Tests: auth protocol tradeoffs, platform-scale security design.*

**Q1. Compare OAuth2, SAML, mTLS, and API-key authentication. For an internal microservice platform, what would you choose?**
> OAuth2 (OIDC): token-based, short-lived, supports delegation — best for user-facing and third-party integrations. SAML: XML-based enterprise SSO — use only when forced by enterprise IdP contracts. mTLS: mutual certificate authentication — each service has a cert, excellent for east-west traffic in zero-trust networks (Istio). API keys: simple but long-lived, hard to rotate — acceptable only for low-risk integrations with strong secret management. For an internal platform: mTLS via service mesh for service-to-service + OAuth2 for human-to-service access. Never use API keys for service-to-service in a modern platform.

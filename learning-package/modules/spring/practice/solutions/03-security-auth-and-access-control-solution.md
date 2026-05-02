# Solution 03: Security, Auth, and Access Control

## Problem Restatement
Harden endpoint authorization, close token validation gaps during key rotation, and prevent PII exposure in logs.

## Assumptions
1. OAuth2 JWT resource server.
2. Roles include `USER`, `ADMIN`, `SUPPORT`.
3. PII includes email, phone, card fragments, address lines.

## Use Cases
1. Admin-only operational APIs accidentally exposed to broader user roles.
2. JWK key rotation windows causing intermittent token verification failures.
3. Incident response audits where logs must be useful but free from sensitive fields.

## Solution Design
1. Least privilege:
- Restrict endpoint access at request matcher and method layers.
- Deny by default for sensitive operations.

2. Token validation:
- Validate issuer and audience.
- Accept bounded clock skew.
- Use JWK rotation without restart.

3. PII controls:
- Redact sensitive fields before logging.
- Add CI pattern check for forbidden logging keys.

## Coding Example
```java
@Configuration
@EnableMethodSecurity
class SecurityConfig {
    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri("https://issuer.example.com/.well-known/jwks.json")
                .build();
        OAuth2TokenValidator<Jwt> issuer = JwtValidators.createDefaultWithIssuer("https://issuer.example.com");
        OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience().contains("orders-api")
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid audience", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuer, audience));
        return decoder;
    }
}

@Service
class OrderPolicyService {
    @PreAuthorize("hasRole('ADMIN') or #ownerId == authentication.name")
    public OrderView viewOrder(String ownerId, String orderId) {
        return find(orderId);
    }
}
```

## Test Strategy
1. Authorization tests:
- Role allowed path and denied path for each sensitive endpoint.

2. Token validation tests:
- Invalid issuer, missing audience, expired token with skew edge.

3. Log safety tests:
- Assert masked output for known sensitive fields.

## Observability
1. Metrics:
- `auth.failure.count{reason=...}`
- `authz.deny.count{endpoint=...}`

2. Logs:
- `requestId`, `subject`, `issuer`, `decision` (never raw token).

3. Alerts:
- Spike in auth failures, deny ratio anomalies, malformed token surge.

## Rollout and Rollback
1. Rollout:
- Dry-run policy checks in logs before hard deny in selected endpoints.

2. Rollback trigger:
- Auth failure rate >3x baseline with valid-client confirmation.

3. Rollback action:
- Roll back only new policy rule set.
- Keep issuer/audience validation and redaction active.

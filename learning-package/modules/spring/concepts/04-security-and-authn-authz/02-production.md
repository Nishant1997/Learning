# Security and AuthN/AuthZ - Production

## Common Production Failures
1. Overly broad role checks allow unintended data access.
2. Missing token validation edge cases (clock skew, stale keys).
3. Sensitive data appears in logs or exception messages.

## Production Practices
1. Use least-privilege role mapping and deny-by-default patterns.
2. Add key rotation and issuer/audience verification controls.
3. Redact PII in logs and enforce forbidden-field checks in CI.
4. Track auth failures, policy denies, and suspicious access patterns.

## Coding Examples

```java
@Configuration
@EnableMethodSecurity
class SecurityConfig {
	@Bean
	SecurityFilterChain api(HttpSecurity http) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health").permitAll()
						.requestMatchers(HttpMethod.GET, "/v1/orders/**").hasAnyRole("USER", "ADMIN")
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
				.build();
	}
}
```

```java
@Service
class OrderAccessService {
	@PreAuthorize("hasRole('ADMIN') or #ownerId == authentication.name")
	public OrderDetails getForUser(String ownerId, String orderId) {
		return load(orderId);
	}
}

@Component
class SecurityLogMasker {
	String maskToken(String token) {
		return token == null || token.length() < 10 ? "***" : token.substring(0, 6) + "***";
	}
}
```

Confidence Boost: This setup demonstrates endpoint security, resource-level authorization, and basic sensitive-data hygiene in one flow.

## Operational Checklist
1. Security headers and auth filters are validated in integration tests.
2. Incident runbook exists for key compromise and mass revocation.
3. Access decisions are traceable by requestId and subject.

## Try It Yourself (15-20 min)
1. Lock down one endpoint from public to role-based access and verify both allow and deny paths.
2. Add issuer and audience validation for JWTs and test one invalid token case.
3. Implement basic sensitive-field masking for logs and confirm redaction in output.

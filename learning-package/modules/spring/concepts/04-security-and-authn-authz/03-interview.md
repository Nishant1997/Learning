# Security and AuthN/AuthZ - Interview

## Questions You Should Answer Clearly
1. How do you secure a stateless API in Spring?
2. How do you design role-based and resource-based authorization together?
3. What are your controls for token replay and key rotation?
4. How do you keep logs useful without exposing sensitive data?

## Strong Answer Signals
1. Mentions policy granularity and least privilege.
2. Covers observability and incident handling for auth failures.
3. Connects security design with developer productivity and operability.

## Coding Examples You Can Explain

```java
@GetMapping("/v1/me")
public Map<String, Object> me(Authentication authentication, Jwt jwt) {
	return Map.of(
			"subject", authentication.getName(),
			"roles", authentication.getAuthorities(),
			"issuer", jwt.getIssuer().toString());
}
```

```java
@Bean
JwtDecoder jwtDecoder() {
	NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri("https://issuer.example.com/.well-known/jwks.json").build();
	OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer("https://issuer.example.com");
	OAuth2TokenValidator<Jwt> audienceValidator = jwt ->
			jwt.getAudience().contains("orders-api")
					? OAuth2TokenValidatorResult.success()
					: OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Missing audience", null));
	decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, audienceValidator));
	return decoder;
}
```

Confidence Boost: Explaining claim validation and principal extraction with code gives strong real-world security credibility.

## Try It Yourself (10-15 min)
1. Explain stateless API security flow from request to authorization decision.
2. Give one example combining role-based and resource-owner based access checks.
3. Describe key-rotation response steps if signing keys are compromised.

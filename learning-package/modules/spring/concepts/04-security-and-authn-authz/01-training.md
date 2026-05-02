# Security and AuthN/AuthZ - Training

## Objective
Learn Spring Security in a way that you can implement, debug, and recall quickly in interviews and real systems.

## 1) Concepts You Must Understand

1. Authentication answers: who are you?
2. Authorization answers: what are you allowed to do?
3. In stateless APIs, token validation happens per request.
4. Endpoint security and method security should be used together for defense-in-depth.

Key flow in Spring Security:
1. Request enters filter chain.
2. Token/session is validated.
3. `SecurityContext` is populated.
4. Access rules are checked.
5. Controller/service executes or request is rejected.

## 2) Code: How To Use It

### A. Basic stateless security config
```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		return http
			.csrf(csrf -> csrf.disable())
			.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/orders/**").hasRole("USER")
				.anyRequest().authenticated())
			.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
			.build();
	}
}
```

### B. Method-level authorization
```java
@Service
public class OrderService {

	@PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
	public OrderDto getOrderForUser(String userId, String orderId) {
		// fetch and return
		return new OrderDto(orderId, userId);
	}
}
```

### C. Access denied and auth failure handlers
```java
@Component
public class ApiAccessDeniedHandler implements AccessDeniedHandler {
	@Override
	public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex) throws IOException {
		res.setStatus(HttpServletResponse.SC_FORBIDDEN);
		res.setContentType("application/json");
		res.getWriter().write("{\"code\":\"ACCESS_DENIED\",\"message\":\"Not allowed\"}");
	}
}
```

## 3) Widely Used Methods and Annotations

Security config and HTTP rules:
1. `HttpSecurity.authorizeHttpRequests(...)`
2. `requestMatchers(...).permitAll()`
3. `requestMatchers(...).hasRole(...)`
4. `anyRequest().authenticated()`
5. `sessionManagement(...STATELESS)`
6. `oauth2ResourceServer(...jwt(...))`

Method security:
1. `@EnableMethodSecurity`
2. `@PreAuthorize(...)`
3. `@PostAuthorize(...)`
4. `@Secured(...)`

Common authentication/authorization classes:
1. `Authentication`
2. `SecurityContextHolder`
3. `AccessDeniedHandler`
4. `AuthenticationEntryPoint`

## 4) Recall Drills

1. Explain auth vs authz in one minute with one API example.
2. Write a minimal `SecurityFilterChain` from memory.
3. Write one `@PreAuthorize` expression from memory.
4. Explain the difference between 401 and 403.

## 5) References

1. Spring Security Reference: https://docs.spring.io/spring-security/reference/
2. Spring Security Method Security: https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html
3. Spring OAuth2 Resource Server JWT: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html

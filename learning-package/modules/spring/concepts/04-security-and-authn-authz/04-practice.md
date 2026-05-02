# Security and AuthN/AuthZ — Practice Problems

## Problem 1: JWT Resource Server Setup

### Problem Statement
Secure all endpoints except `/actuator/health` with JWT validation using your IdP issuer URL.

### Expected Approach Hint
- Configure `SecurityFilterChain` with OAuth2 resource server JWT.
- Set `issuer-uri`.
- Disable session creation for stateless API.

### Acceptance Criteria
- `/actuator/health` is public.
- Protected endpoints return 401 without token.
- Valid token with correct claims can access protected endpoint.

---

## Problem 2: Method-Level Authorization

### Problem Statement
Only admins or the resource owner should view order details.

### Expected Approach Hint
- Enable method security.
- Use `@PreAuthorize("hasRole('ADMIN') or #ownerId == authentication.name")`.

### Acceptance Criteria
- Owner and admin access allowed.
- Other authenticated users get 403.
- Security tests cover allow and deny paths.

---

## Problem 3: Authority Mapping Mismatch

### Problem Statement
JWT carries permissions in `permissions` claim, but `@PreAuthorize` checks fail due to missing mapped authorities.

### Expected Approach Hint
- Provide custom `JwtAuthenticationConverter`.
- Configure claim name and authority prefix.

### Acceptance Criteria
- Authorities appear correctly in `Authentication`.
- Required endpoints no longer return false 403.
- Unit/integration test proves mapping logic.

---

## Problem 4: Prevent Sensitive Log Leakage

### Problem Statement
Security audit found tokens and credentials in logs.

### Expected Approach Hint
- Add request logging filter with redaction.
- Ensure no full headers/body with secrets are logged.

### Acceptance Criteria
- Authorization header values are never persisted in logs.
- Logging policy documented in README/runbook.
- CI grep check catches accidental sensitive logging.

---

## Problem 5: CORS + Security Integration

### Problem Statement
Browser clients fail due to CORS preflight errors while curl works.

### Expected Approach Hint
- Add `CorsConfigurationSource` and call `.cors()` in security chain.
- Permit and validate required headers/methods/origins.

### Acceptance Criteria
- Browser preflight `OPTIONS` succeeds.
- Allowed origins work; disallowed origins blocked.
- CORS config is environment-specific and controlled.

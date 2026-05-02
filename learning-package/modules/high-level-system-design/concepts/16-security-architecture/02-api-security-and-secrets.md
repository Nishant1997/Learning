# API Security and Secrets Management

## What
API security protects endpoints from abuse and data leakage. Secrets management protects credentials, keys, and tokens.

## Why
Most severe incidents come from broken authorization, leaked secrets, and weak endpoint controls.

## How
### API controls
- Strong authN (OIDC/JWT).
- Service-layer authZ (ownership + role checks).
- Rate limits and quotas.
- Request validation, schema enforcement, body size limits.
- WAF rules for common injection patterns.

### Secrets controls
- Never commit secrets to git.
- Store in Vault/Secrets Manager/Key Vault.
- Rotate automatically with short-lived credentials.
- Audit all secret reads and changes.

## Build From Scratch
- Add API gateway auth policy + per-route scopes.
- Add ownership checks in service methods.
- Inject runtime secrets from secret manager.
- Mask secrets in logs and traces.

## Managed Services
- AWS Secrets Manager / SSM Parameter Store
- Azure Key Vault
- GCP Secret Manager
- HashiCorp Vault

## Failure Modes
- IDOR/BOLA from missing ownership checks.
- Long-lived leaked tokens.
- Secret exposure in logs or crash dumps.

## Interview Q&A
Q: Why is gateway auth not enough?
A: Internal calls and logic paths still require service-layer authorization; gateway checks alone are not sufficient defense.
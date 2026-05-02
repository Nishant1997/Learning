# AuthN, AuthZ, OAuth2, JWT

This file is the focused split for identity fundamentals in security architecture.

## What
- AuthN: verifies identity.
- AuthZ: verifies permissions.
- OAuth2/OIDC: delegated authorization and user identity flow.
- JWT: portable signed access token format.

## Why
Identity and access boundaries are the first line of defense for APIs and microservices.

## How
- Use OIDC Authorization Code + PKCE for user login.
- Use short-lived JWT access tokens and rotated refresh tokens.
- Validate signature, issuer, audience, expiry on every request.
- Enforce authorization both at gateway and service layer.

## Build Checklist
- IdP: Auth0/Keycloak/Cognito/Okta
- JWKS endpoint integration
- Role/scope mapping in API gateway and service annotations
- Ownership checks for resource-level access

## Common Pitfalls
- Missing ownership checks (IDOR/BOLA)
- Long-lived tokens
- Trusting token payload without signature verification
- Treating authentication as authorization

## Interview Q&A
Q: Why asymmetric JWT (RS256) over HS256 in microservices?
A: RS256 keeps the private key only at the issuer and distributes only public keys to validators, reducing blast radius.
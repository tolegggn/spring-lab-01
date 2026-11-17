# Laboratory 11 — Token-Based and Federated Security

**Tolegen Alikhan · 2406-IS · Variant 2 · RWPSF 3305**

Repository branch: https://github.com/tolegggn/spring-lab-01/tree/lab10. The offline policy exercise is in lab11/ and the interactive workshop is part of the root Spring application.

## Aim and implementation

Inspect the synthetic JWT, explain OAuth/OIDC and PKCE, evaluate RBAC and ABAC, and design a secure invoice API decision. This continues the Spring project: `/lab11` is an interactive workshop; `lab11/policy_exercise.py` reproduces decisions offline. No real credentials are used. The program is a policy simulator, not a cryptographic signature verifier or an OAuth server.

## Task A — Sample JWT

1. A signed compact JWT has three Base64URL parts: **header.payload.signature**.
2. `iss=https://identity.example.edu` identifies the issuer; `sub=user-1042` identifies the subject within that issuer.
3. `aud=https://api.example.edu` identifies the intended API, not the browser client.
4. The space-delimited scope `invoices:read profile` represents invoice-reading and profile permissions as defined by the issuer. It does not grant invoice updates or user administration. The word profile alone does not make this an ID Token.
5. `finance-analyst` is a role; `department=finance` is a subject attribute. Neither replaces token validation.
6. The handout sample has no verifiable signature. A header claiming RS256 does not establish that anyone signed it. It cannot authenticate a request.

`kid=training-key-01` selects a key only within an independently trusted issuer key set. It must never select an arbitrary token-supplied URL. `iat=1794301200` is 10 November 2026, 09:00 UTC; `exp=1794304800` is 10:00 UTC the same day. Its teaching lifetime is one hour, and it is expired on the date of this work. Positive simulator fixtures use the explicit historical classroom time 09:10 UTC on 10 November; they do not make the unsigned sample acceptable.

## Task B — Validation checklist

| Check | Given negative scenario | Result | API response |
| --- | --- | --- | --- |
| Signature | Cannot verify with trusted issuer key | FAIL | Reject, 401 |
| Issuer | Differs from configured identity provider | FAIL | Reject, 401 |
| Audience | Intended for another API | FAIL | Reject, 401 |
| Expiry | Now is later than expiry | FAIL | Reject, 401 |
| Scope | Valid access token lacks invoices:read | FAIL | Deny, 403 |
| Token purpose | ID Token submitted to the API | FAIL | Reject, 401 |

Base64URL is a reversible encoding, so anyone can create or change a decoded header and payload. Successful decoding does not demonstrate who issued the data or whether it was modified. Authenticity requires cryptographic verification with a key trusted independently of the token and an explicitly permitted algorithm. Even a correctly signed token must satisfy issuer, audience, time, purpose and authorization checks before data is returned.

## Task C — OAuth 2.1 and OIDC

Numbers for the statements **in printed order**: **5, 3, 1, 6, 2, 4**.

Chronological order:

1. Client creates a random code_verifier and its S256 code_challenge.
2. Client redirects to the authorization endpoint with state, registered redirect URI, scopes and challenge.
3. User authenticates and grants consent.
4. Authorization server redirects to the registered URI with a short-lived authorization code and state.
5. Client checks state and exchanges code + verifier at the token endpoint. Server checks the code's client/redirect binding, single use and PKCE verifier.
6. Authorization server returns tokens. The client uses an access token for the API and validates the OIDC ID Token for its own authentication session.

![Client, authorization server and resource server flow](oauth-flow.png)

```mermaid
sequenceDiagram
    participant C as Client
    participant A as Authorization server
    participant R as Resource server
    C->>C: 1. Generate verifier and challenge
    C->>A: 2. Redirect with state, scopes, URI, challenge
    A->>A: 3. User authentication and consent
    A-->>C: 4. Redirect with code and state
    C->>A: 5. Check state; exchange code and verifier
    A-->>C: 6. Access token (+ OIDC ID Token for client)
    C->>R: GET invoice with access token
    R->>R: Verify token, scope and application policy
    R-->>C: Invoice / 401 / 403
```

- PKCE mitigates code interception: a stolen code alone cannot be redeemed without the original verifier. It does not replace TLS or exact redirect-URI checks.
- State binds the response to the initiating browser transaction and helps prevent login CSRF. It must be unpredictable and checked. In OIDC, validate nonce too when one was sent.
- An access token conveys delegated authorization to a resource server and can be opaque or a JWT. An ID Token describes an authentication event for the OIDC client and is not an API access credential.
- The authorization server issues tokens. The resource server validates access tokens, enforces policy and returns protected data.

## Task D — RBAC

| User | Role | Action | Decision and determining permission |
| --- | --- | --- | --- |
| Alex | viewer | invoices:read | ALLOW: viewer includes invoices:read |
| Alex | viewer | invoices:update | DENY: viewer has no update permission |
| Sam | finance-analyst | reports:read | ALLOW: finance-analyst includes reports:read |
| Riley | billing-admin | users:manage | ALLOW: billing-admin includes users:manage |

Advantage: central, auditable permission sets simplify common assignments. Limitation: a role cannot express invoice department or device status without additional policy or role proliferation. The supplied roles are not an automatic hierarchy: billing-admin has no reports:read permission.

## Task E — ABAC

| Case | Department | Classification | Managed device | Decision |
| --- | --- | --- | --- | --- |
| 1 | finance = finance | internal: allowed | yes | ALLOW: all conditions hold |
| 2 | sales != finance | internal: allowed | yes | DENY: department mismatch |
| 3 | finance = finance | confidential: forbidden | yes | DENY: classification not permitted |
| 4 | finance = finance | public: allowed | no | DENY: unmanaged device |

The three conditions are joined with AND. Public classification does not bypass the other checks. Missing or untrusted attributes fail closed. An extension could require resource.owner_id to equal subject.sub for owner-only operations, or a server-maintained working-hours window. Device state must come from trusted attestation or a management service, not an arbitrary request header. The workshop checkbox is a simulation control only.

## Task F — Secure invoice API design

Decision process for GET /invoices/{id}:

1. Require TLS and a syntactically acceptable bearer token. Missing credentials produce 401.
2. Verify the signature using configured issuers, allowed algorithms and trusted keys. Reject alg=none and arbitrary token-directed key URLs.
3. Validate exact issuer, this API's audience, expiry, not-before when present and sensible issued-at values with a small documented clock skew.
4. Enforce access-token purpose using the issuer's documented profile: for example typ=at+jwt with dedicated audience/key policies. JWT encoding alone does not establish purpose. An ID Token is rejected even if signed. The simulator's token_use=access is a synthetic contract, not a universal OAuth claim.
5. Require a nonempty subject and the exact invoices:read scope. A valid token without the scope receives 403.
6. Load invoice department and classification from the database. Do not trust resource attributes supplied by the requester.
7. Enforce ABAC: matching department, internal/public classification and trusted managed-device state. Missing attributes or failed conditions produce 403. A consistent 404 policy may additionally conceal resource existence.
8. Audit the decision and only then return authorized fields.

Required claims: issuer, subject, audience, expiry, issued-at, not-before where applicable, purpose/profile, scope and trusted department. Server-side inputs: invoice ID/department/classification, verified device state, current time and policy version.

| Negative test | Expected outcome |
| --- | --- |
| Decodable payload, but missing or tampered signature | 401, no invoice |
| Valid signature, wrong issuer or audience | 401, no invoice |
| Expired/not-yet-valid token or ID Token | 401, no invoice |
| Valid access token has only profile scope | 403, no invoice |
| Sales subject requests finance invoice | 403, no invoice |
| Device is unmanaged | 403, no invoice |

Audit: UTC time, correlation ID, validated issuer/subject when available, action, resource identifier, decision, bounded reason code and policy version. Do not record bearer tokens, Authorization headers, session cookies, passwords or invoice bodies. Invalid-token claims must not be logged as an authenticated identity. Restrict audit access/retention and avoid exposing internal validation details to callers.

## Reproduction and evidence

Run `python3 lab11/policy_exercise.py`, then `python3 -m unittest discover -s lab11 -p 'test_*.py' -v`. The 20 tests cover the handout matrices, negative validation cases, expiry boundary, scope matching and positive policy fixtures. See policy-results.txt and test-results.txt. Positive fixtures explicitly simulate a trusted signature result; this is not proof of cryptographic JWT verification.

## Browser workshop evidence

The same running Spring application exposes the synthetic workshop at /lab11. The following original screenshots were captured in Chrome on the student's Windows installation at localhost:8080/lab11. The selected role viewer requesting invoices:update produces DENY. The finance subject requesting a finance/internal invoice from a managed device produces ALLOW. Keeping the other attributes and clearing Managed device produces DENY — device is unmanaged. The selected inputs and results are visible together in the captures. These controls illustrate policies; they do not authenticate a real API or demonstrate cryptographic JWT verification.

![Windows workshop: RBAC denies invoice updates to viewer while ABAC permits the matching managed-device request](screenshots/windows/01-rbac-deny-abac-allow.jpeg)
![Windows workshop: ABAC rejects the same request when Managed device is cleared](screenshots/windows/02-abac-unmanaged-deny.jpeg)

## Conclusion

Token-based security requires a clear separation between reading a token, authenticating its issuer and authorizing an operation. The laboratory sample was useful for interpreting claims, but its unsigned contents could never establish identity. A real resource server must verify a permitted signature algorithm with a trusted key, then validate the issuer, audience, time window and access-token purpose before considering permissions. An OIDC ID Token is intended for the client and cannot replace an access token at the API.

RBAC made the supplied decisions easy to audit because each role mapped to a small, explicit permission set. Its limitation appeared when access depended on the invoice department or device state. ABAC expressed those contextual restrictions directly, but required reliable attribute sources and careful handling of missing values. Combining a required scope with ABAC produced a precise invoice-reading rule without creating a separate role for every department and device condition.

The positive and negative fixtures showed why decoding, a valid signature and a familiar role are each insufficient alone. PKCE protects code redemption, while state correlates the authorization response. The most important practical lesson was to fail closed, distinguish invalid credentials from insufficient permissions, and preserve useful decision evidence without recording bearer tokens or sensitive resource contents.

## References

RFC 7519; RFC 9700; OpenID Connect Core 1.0; the supplied Laboratory 11 handout. This is a conceptual Authorization Code with PKCE exercise, not a deployed identity-provider integration.

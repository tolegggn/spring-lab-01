"""Lab 11: synthetic policy decisions, NOT a JWT signature verifier or OAuth server.

signature_verified is a simulated outcome from a trusted verifier. Decoding JSON
or setting this flag in client-supplied data must never authenticate a real API.
"""
from dataclasses import dataclass
from datetime import datetime, timezone
import math

HEADER = {"alg": "RS256", "typ": "JWT", "kid": "training-key-01"}
SAMPLE = {
    "iss": "https://identity.example.edu", "sub": "user-1042",
    "aud": "https://api.example.edu", "iat": 1794301200, "exp": 1794304800,
    "scope": "invoices:read profile", "roles": ["finance-analyst"], "department": "finance",
}
PERMISSIONS = {
    "viewer": {"invoices:read"},
    "finance-analyst": {"invoices:read", "reports:read"},
    "billing-admin": {"invoices:read", "invoices:update", "users:manage"},
}

def rbac(role, action):
    return action in PERMISSIONS.get(role, set())

def abac(subject_department, resource_department, classification, device_managed):
    if not subject_department or subject_department != resource_department:
        return False, "department mismatch"
    if classification not in {"internal", "public"}:
        return False, "classification not permitted"
    if device_managed is not True:
        return False, "device unmanaged"
    return True, "all conditions hold"

@dataclass(frozen=True)
class Decision:
    status: int
    reason: str

def training_invoice_decision(claims, *, signature_verified, header=None,
                              now=1794301800, resource_department="finance",
                              classification="internal", device_managed=True):
    """Evaluate synthetic fixtures at a fixed classroom time; never verify a real token."""
    header = HEADER if header is None else header
    if not signature_verified or header.get("alg") != "RS256":
        return Decision(401, "untrusted signature or algorithm")
    if claims.get("iss") != SAMPLE["iss"]:
        return Decision(401, "wrong issuer")
    audience = claims.get("aud")
    if not (audience == SAMPLE["aud"] or isinstance(audience, list) and SAMPLE["aud"] in audience):
        return Decision(401, "wrong audience")
    exp, nbf, iat = claims.get("exp"), claims.get("nbf", 0), claims.get("iat")
    if not all(isinstance(t, (int, float)) and not isinstance(t, bool) and math.isfinite(t) for t in [exp, nbf, iat]):
        return Decision(401, "invalid time claims")
    if now >= exp or now < nbf or iat > now:
        return Decision(401, "expired or not yet valid")
    # token_use is an explicit training contract; real profiles may use typ=at+jwt,
    # an issuer-specific claim or separate audience/key policies instead.
    if claims.get("token_use") != "access" or not claims.get("sub"):
        return Decision(401, "wrong token purpose or missing subject")
    scope = claims.get("scope")
    if not isinstance(scope, str) or "invoices:read" not in scope.split():
        return Decision(403, "missing invoices:read scope")
    allow, reason = abac(claims.get("department"), resource_department, classification, device_managed)
    return Decision(200 if allow else 403, reason)

def demonstrations():
    print("Task A: illustrative unsigned sample ->", training_invoice_decision(SAMPLE, signature_verified=False))
    print("iat:", datetime.fromtimestamp(SAMPLE['iat'], timezone.utc).isoformat())
    print("exp:", datetime.fromtimestamp(SAMPLE['exp'], timezone.utc).isoformat())
    for user, role, action in [
        ('Alex', 'viewer', 'invoices:read'), ('Alex', 'viewer', 'invoices:update'),
        ('Sam', 'finance-analyst', 'reports:read'), ('Riley', 'billing-admin', 'users:manage'),
    ]:
        print('Task D:', user, role, action, 'ALLOW' if rbac(role, action) else 'DENY')
    for i, row in enumerate([
        ('finance', 'finance', 'internal', True), ('sales', 'finance', 'internal', True),
        ('finance', 'finance', 'confidential', True), ('finance', 'finance', 'public', False),
    ], 1):
        print('Task E:', i, abac(*row))
    valid = dict(SAMPLE, token_use='access')
    print('Task F: trusted synthetic access-token fixture ->', training_invoice_decision(valid, signature_verified=True))

if __name__ == '__main__':
    demonstrations()

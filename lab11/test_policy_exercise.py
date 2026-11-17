import unittest
from policy_exercise import *

class PolicyTests(unittest.TestCase):
    def setUp(self):
        self.claims = dict(SAMPLE, token_use='access')
    def decision(self, **kwargs):
        return training_invoice_decision(self.claims, signature_verified=True, **kwargs)
    def test_rbac_handout_matrix(self):
        for role, action, expected in [
            ('viewer','invoices:read',True), ('viewer','invoices:update',False),
            ('finance-analyst','reports:read',True), ('billing-admin','users:manage',True),
            ('unknown','invoices:read',False),
        ]:
            with self.subTest(role=role, action=action): self.assertEqual(rbac(role,action),expected)
    def test_abac_handout_matrix(self):
        for dept, classification, device, expected in [
            ('finance','internal',True,True), ('sales','internal',True,False),
            ('finance','confidential',True,False), ('finance','public',False,False),
        ]:
            with self.subTest(dept=dept, classification=classification, device=device):
                self.assertEqual(abac(dept,'finance',classification,device)[0],expected)
    def test_unsigned_handout_rejected(self):
        self.assertEqual(training_invoice_decision(SAMPLE,signature_verified=False).status,401)
    def test_synthetic_allowed_request(self): self.assertEqual(self.decision().status,200)
    def test_wrong_algorithm(self):
        for header in [{}, {'alg':'none'}, {'alg':'RS512'}]:
            with self.subTest(header=header): self.assertEqual(self.decision(header=header).status,401)
    def test_wrong_issuer(self):
        self.claims['iss']='https://untrusted.example'
        self.assertEqual(self.decision().status,401)
    def test_wrong_audience(self):
        self.claims['aud']='another-api'
        self.assertEqual(self.decision().status,401)
    def test_audience_array(self):
        self.claims['aud']=[SAMPLE['aud'],'other']
        self.assertEqual(self.decision().status,200)
    def test_expiry_boundary(self): self.assertEqual(self.decision(now=SAMPLE['exp']).status,401)
    def test_not_before(self):
        self.claims['nbf']=1794302000
        self.assertEqual(self.decision().status,401)
    def test_malformed_time(self):
        for value in ['tomorrow', float('nan'), float('inf'), True]:
            with self.subTest(value=value):
                self.claims['exp']=value
                self.assertEqual(self.decision().status,401)
    def test_future_issued_at(self):
        self.claims['iat']=1794302000
        self.assertEqual(self.decision().status,401)
    def test_id_token(self):
        self.claims['token_use']='id'
        self.assertEqual(self.decision().status,401)
    def test_missing_subject(self):
        del self.claims['sub']
        self.assertEqual(self.decision().status,401)
    def test_missing_scope(self):
        self.claims['scope']='profile'
        self.assertEqual(self.decision().status,403)
    def test_scope_not_substring(self):
        self.claims['scope']='not-invoices:read'
        self.assertEqual(self.decision().status,403)
    def test_department_policy(self):
        self.claims['department']='sales'
        self.assertEqual(self.decision().status,403)
    def test_resource_policy(self): self.assertEqual(self.decision(classification='confidential').status,403)
    def test_device_policy(self): self.assertEqual(self.decision(device_managed=False).status,403)
    def test_unknown_device_denied(self): self.assertEqual(self.decision(device_managed='yes').status,403)

if __name__ == '__main__': unittest.main(verbosity=2)

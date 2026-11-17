'use strict';
const permissions = {
    'viewer': ['invoices:read'],
    'finance-analyst': ['invoices:read', 'reports:read'],
    'billing-admin': ['invoices:read', 'invoices:update', 'users:manage']
};
document.getElementById('evaluate-rbac').addEventListener('click', () => {
    const role = document.getElementById('role').value;
    const action = document.getElementById('action').value;
    const allowed = permissions[role]?.includes(action) === true;
    document.getElementById('rbac-result').textContent = `${allowed ? 'ALLOW' : 'DENY'} — ${role} ${allowed ? 'has' : 'does not have'} ${action}.`;
});
document.getElementById('evaluate-abac').addEventListener('click', () => {
    let reason = '';
    if (document.getElementById('department').value !== 'finance') reason = 'department mismatch';
    else if (!['internal', 'public'].includes(document.getElementById('classification').value)) reason = 'classification not permitted';
    else if (!document.getElementById('managed').checked) reason = 'device is unmanaged';
    document.getElementById('abac-result').textContent = reason ? `DENY — ${reason}.` : 'ALLOW — all three conditions hold.';
});

# User Roles & Permissions

Every permission is enforced on the backend via `AuthenticationFilter`, `BaseServlet.requireRole(...)`, and service-layer resource ownership checks.

| Capability | Material Owner | Individual Collector | Recycling Company (Unverified) | Recycling Company (Verified) | Administrator |
| --- | :---: | :---: | :---: | :---: | :---: |
| Browse & search materials | Yes | Yes | Yes | Yes | Yes |
| Create / edit / delete own materials | Yes | No | No | No | Moderate |
| Upload material images | Yes (own) | No | No | No | Yes |
| Submit purchase / collection requests | No | Yes | Blocked (403) | Yes (Bulk) | No |
| Accept / reject / ready / complete requests | Yes (own materials) | No | No | No | Yes |
| Cancel eligible requests | Yes (own materials) | Yes (own requests) | No | Yes (own requests) | Yes |
| Manage company profile & upload docs | No | No | Yes | Yes | No |
| View company verification docs | No | No | Own only | Own only | All |
| Approve / reject / suspend companies | No | No | No | No | Yes |
| Participant messaging | Yes | Yes | Yes | Yes | Yes |
| Suspend users / moderate listings / audit logs | No | No | No | No | Yes |

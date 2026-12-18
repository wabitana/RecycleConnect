# REST API Documentation

All responses use a consistent JSON envelope:

```json
{
  "success": true,
  "message": "Human-readable status message",
  "data": {},
  "errors": null
}
```

Validation failures return `422 Unprocessable Entity` with a field-keyed `errors` map. Authenticated `POST`/`PUT`/`DELETE` endpoints require a valid session cookie (`RC_SESSION`) and `X-CSRF-Token` header.

## Health & Public Endpoints

- `GET /api/health` — Database & service health status (`200` UP / `503` DEGRADED).
- `GET /api/public/stats` — Real-time public counts (`availableMaterials`, `verifiedCompanies`, `completedCollections`, `totalRecycledQuantity`).
- `GET /api/public/announcements` — Active platform announcements.

## Authentication (`/api/auth/*`)

- `POST /api/auth/register` — Register `MATERIAL_OWNER`, `INDIVIDUAL_COLLECTOR`, or `RECYCLING_COMPANY` (`201`).
- `POST /api/auth/login` — Authenticate with email/password, establish `HttpSession`, issue `XSRF-TOKEN` (`200`).
- `POST /api/auth/logout` — Invalidate session (`200`).
- `GET /api/auth/me` — Return authenticated user + company summary + CSRF token (`200` / `401`).
- `GET /api/auth/csrf` — Issue CSRF token (`200`).
- `POST /api/auth/forgot-password` — Generate SHA-256 hashed reset token (`200`).
- `POST /api/auth/reset-password` — Reset password with valid token (`200`).

## Users (`/api/users/*`)

- `GET /api/users/me` — Current user profile.
- `PUT /api/users/me` — Update personal profile.
- `GET /api/users/{id}` — Public non-sensitive profile summary.

## Materials (`/api/materials/*`)

- `GET /api/materials` — Paginated search (`search`, `categoryId`, `city`, `minPrice`, `maxPrice`, `minQuantity`, `quality`, `pricingType`, `availabilityStatus`, `sortBy`, `page`, `pageSize`).
- `GET /api/materials/categories` — List material categories (`?activeOnly=true|false`).
- `GET /api/materials/{id}` — Material details + images.
- `GET /api/materials/my-listings` — Authenticated owner's listings.
- `POST /api/materials` — Create material (`MATERIAL_OWNER`).
- `PUT /api/materials/{id}` — Update owned listing (`MATERIAL_OWNER` / `ADMIN`).
- `DELETE /api/materials/{id}` — Soft-remove owned listing if no active reservations (`MATERIAL_OWNER` / `ADMIN`).
- `POST /api/materials/{id}/images` — Multipart upload of material images (`images` field).
- `DELETE /api/materials/{id}/images/{imageId}` — Remove an image.

## Requests & Transactions (`/api/requests/*`)

- `POST /api/requests` — Submit request (`INDIVIDUAL_COLLECTOR` or `VERIFIED` `RECYCLING_COMPANY`).
- `GET /api/requests/my-requests` — Requester's submitted requests (`status`, `page`, `pageSize`).
- `GET /api/requests/incoming` — Owner's incoming requests (`status`, `page`, `pageSize`).
- `GET /api/requests/transactions` — User's transaction history.
- `GET /api/requests/{id}` — Request details (participants or `ADMIN` only).
- `PUT /api/requests/{id}/accept` — Owner accepts request & atomically reserves quantity (`SELECT ... FOR UPDATE`).
- `PUT /api/requests/{id}/reject` — Owner rejects `PENDING` request.
- `PUT /api/requests/{id}/ready` — Owner marks `ACCEPTED` request `READY_FOR_COLLECTION`.
- `PUT /api/requests/{id}/complete` — Owner confirms `READY_FOR_COLLECTION` -> `COMPLETED`.
- `PUT /api/requests/{id}/cancel` — Authorized participant cancels request (restores reserved quantity if `ACCEPTED`/`READY_FOR_COLLECTION`).

## Recycling Companies (`/api/companies/*`)

- `POST /api/companies/register` — Create company profile (`RECYCLING_COMPANY`).
- `GET /api/companies/me` — Get own company profile & documents.
- `PUT /api/companies/me` — Update company profile.
- `POST /api/companies/documents` — Multipart document upload (`file`, `documentType`).
- `GET /api/companies/verification-status` — Current verification status & rejection reason.

## Notifications, Messaging & Reports

- `GET /api/notifications` — List notifications & `unreadCount`.
- `PUT /api/notifications/{id}/read` — Mark notification read.
- `PUT /api/notifications/read-all` — Mark all notifications read.
- `GET /api/conversations` — List participant conversations.
- `GET /api/conversations/{id}/messages` — Load messages & mark incoming read (participants/`ADMIN` only).
- `POST /api/conversations/{id}/messages` — Send message in conversation.
- `POST /api/reports` — Submit report against `MATERIAL`, `USER`, `COMPANY`, or `REQUEST`.

## Files (`/api/files/*`)

- `GET /api/files/materials/{filename}` — Public material image stream.
- `GET /api/files/company-docs/{filename}` — Authenticated & authorized private document stream (owning company or `ADMIN` only).

## Administration (`/api/admin/*` — `ADMIN` only)

- `GET /api/admin/dashboard` — Real DB metrics + category/location/status/growth analytics + recent activity.
- `GET /api/admin/users` (filters: `search`, `role`, `status`, `emailVerified`, `sortBy`, `page`, `pageSize`) | `GET /api/admin/users/counts` | `GET /api/admin/users/{id}`
- `POST /api/admin/users` | `PUT /api/admin/users/{id}` | `DELETE /api/admin/users/{id}`
- `PUT /api/admin/users/{id}/status` | `PUT /api/admin/users/{id}/verify-email` | `PUT /api/admin/users/{id}/2fa` | `PUT /api/admin/users/{id}/reset-password`
- `POST /api/admin/users/{id}/message-email` | `POST /api/admin/users/bulk-action` (`ACTIVATE`, `SUSPEND`, `VERIFY_EMAIL`, `DISABLE_2FA`, `DELETE`)
- `GET /api/admin/companies` | `PUT /api/admin/companies/{id}/review` (and `/approve`, `/reject`, `/suspend`)
- `GET /api/admin/materials` | `PUT /api/admin/materials/{id}/moderate`
- `GET /api/admin/requests`
- `POST /api/admin/categories` | `PUT /api/admin/categories/{id}`
- `GET /api/admin/reports` | `PUT /api/admin/reports/{id}/resolve`
- `GET /api/admin/audit-logs`
- `GET /api/admin/settings` | `PUT /api/admin/settings`
- `GET /api/admin/announcements` | `POST /api/admin/announcements`
- `POST /api/admin/benchmarks` — Create or update regional commodity spot price benchmarks.
- `GET /api/admin/manifests` | `PUT /api/admin/manifests/{requestId}/verify` — Audit and verify/dispute digital collection manifests.
- `PUT /api/admin/materials/{id}/featured` — Feature or unfeature listings (`{ "featured": true|false }`).
- `GET /api/admin/reviews` | `DELETE /api/admin/reviews/{id}` — Review moderation.
- `GET /api/admin/support-tickets` | `PUT /api/admin/support-tickets/{id}/reply` — Support helpdesk triage.
- `GET /api/admin/impact-certificates` | `GET /api/admin/webhooks` | `GET /api/admin/schedules` — Platform-wide oversight.
- `GET /api/admin/contact-messages` | `PUT /api/admin/contact-messages/{id}/reply` — Public Contact Us inbox & email replies.
- `GET /api/admin/email-logs` | `POST /api/admin/test-email` — SMTP email audit history and live SMTP test trigger.

## Email Verification, 2FA, Preferences & Public Contact Endpoints

- `POST /api/auth/verify-email` — Verify user email via URL token (`token`) or `email` + 6-digit `code`.
- `POST /api/auth/resend-verification` — Issue a fresh email verification link & 6-digit OTP code.
- `POST /api/auth/verify-2fa` — Complete login for 2FA-enabled accounts using `challengeToken` and emailed 6-digit `code`.
- `PUT /api/auth/2fa` — Enable/disable email two-factor authentication (`{ "enabled": true|false }`).
- `PUT /api/auth/email-preferences` — Enable/pause event email alerts (`{ "emailNotificationsEnabled": true|false }`).
- `POST /api/public/contact` — Submit public Contact Us inquiry (stored in `contact_messages`, forwarded to support inbox, and confirmed by email).

## Circular Ecosystem API (`/api/ecosystem/*`)

- `GET /api/ecosystem/benchmarks` *(public)* — Regional commodity price benchmarks (min/avg/max ETB & trend).
- `GET /api/ecosystem/wanted` *(public)* | `POST /api/ecosystem/wanted` — Reverse RFQ wanted material tenders.
- `POST /api/ecosystem/wanted/{id}/offers` | `PUT /api/ecosystem/offers/{offerId}/accept|decline` — Owner offers on buyer tenders.
- `GET /api/ecosystem/leaderboard` *(public)* — Sustainability Eco-Points leaderboard.
- `GET /api/ecosystem/passports/{materialId}` *(public)* | `POST /api/ecosystem/passports/{materialId}` — Digital Resource Passports.
- `GET /api/ecosystem/watchlist` | `POST/DELETE /api/ecosystem/watchlist/{materialId}` — Saved watchlist.
- `GET /api/ecosystem/saved-searches` | `POST /api/ecosystem/saved-searches` | `DELETE /api/ecosystem/saved-searches/{id}` — Saved search alerts.
- `GET /api/ecosystem/smart-matches` — Role-aware AI smart matchmaker.
- `GET /api/ecosystem/schedules` | `POST /api/ecosystem/schedules` | `PUT /api/ecosystem/schedules/{id}/status` — Recurring pickup & route schedules.
- `GET /api/ecosystem/manifests` | `PUT /api/ecosystem/manifests/{requestId}/owner-sign` | `PUT /api/ecosystem/manifests/{requestId}/collector-handoff` | `PUT /api/ecosystem/manifests/{requestId}/weighbridge` — Chain-of-custody E-Manifests and weighbridge net-weight tickets.
- `GET/POST /api/ecosystem/requests/{requestId}/counter-offers` | `PUT /api/ecosystem/counter-offers/{offerId}/accept|reject` — Price/volume counter-offer negotiations.
- `GET /api/ecosystem/impact` — ESG Impact Certificates (CO₂e, water, energy, carbon credits) and Eco-Points ledger.
- `GET /api/ecosystem/users/{userId}/reviews` *(public)* | `POST /api/ecosystem/reviews` — Trust ratings & completed-transaction reviews.
- `GET/POST /api/ecosystem/company/branches` | `GET/POST /api/ecosystem/company/fleet` | `PUT /api/ecosystem/company/fleet/{id}/status` — Multi-branch MRF & vehicle fleet directory.
- `GET/POST /api/ecosystem/webhooks` | `PUT /api/ecosystem/webhooks/{id}/toggle` — ERP / compliance webhook integrations.
- `GET/POST /api/ecosystem/support-tickets` — Platform helpdesk tickets.

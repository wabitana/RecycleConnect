# Database Design — Neon PostgreSQL

## Schema Overview

The schema (`database/schema.sql` and `backend/src/main/resources/db/migrations/`) defines 19 normalized relational tables using `TIMESTAMPTZ` for timestamps, `NUMERIC(14,3)` for quantities, `NUMERIC(14,2)` for prices, foreign keys, check constraints, and search indexes.

### Core Tables

1. **`roles`**: `MATERIAL_OWNER`, `INDIVIDUAL_COLLECTOR`, `RECYCLING_COMPANY`, `ADMIN`.
2. **`users`**: Account credentials (BCrypt `password_hash`), contact/location (`city`, `region`, `country` defaulting to `'Ethiopia'`), `account_status` (`ACTIVE`, `SUSPENDED`, `PENDING`).
3. **`companies`**: 1:1 with `RECYCLING_COMPANY` user (`user_id` unique), unique `registration_number`, `verification_status` (`PENDING`, `UNDER_REVIEW`, `VERIFIED`, `REJECTED`, `SUSPENDED`), `rejection_reason`, `verified_by`, `verified_at`.
4. **`company_documents`**: Private verification documents stored outside webroot (`stored_filename`, `content_type`, `file_size`, `storage_provider`).
5. **`material_categories`**: Seeded with 9 categories (Plastic, Paper and Cardboard, Glass, Metal, Electronic Waste, Rubber, Textile, Organic Recyclable Materials, Other Recyclable Materials).
6. **`materials`**: Owner listings with `quantity`, `available_quantity`, `reserved_quantity`, `CHECK (available_quantity + reserved_quantity <= quantity)`, `quality`, `condition`, `pricing_type`, `expected_price`, `currency` (default `ETB`), `availability_status`.
7. **`material_images`**: Multiple images per material listing with `is_primary` and `sort_order`.
8. **`material_requests`**: Collector/verified company requests (`PURCHASE` or `COLLECTION`), `requested_quantity`, `proposed_price`, `status` (`PENDING`, `ACCEPTED`, `REJECTED`, `READY_FOR_COLLECTION`, `COMPLETED`, `CANCELLED`).
9. **`transactions`**: 1:1 with accepted `material_requests` (`RESERVED`, `READY_FOR_COLLECTION`, `COMPLETED`, `CANCELLED`).
10. **`conversations`** & **`messages`**: Request-scoped participant messaging with `is_read` and `read_at`.
11. **`notifications`**: User notifications with `type`, `reference_type`, `reference_id`, `is_read`.
12. **`reviews`**: Optional post-transaction participant rating (`1..5`).
13. **`reports`**: User-submitted reports against materials, users, companies, or requests (`OPEN`, `UNDER_REVIEW`, `RESOLVED`, `DISMISSED`).
14. **`audit_logs`**: Immutable trail of logins, registrations, suspensions, verifications, listing moderations, and settings changes.
15. **`password_reset_tokens`**: SHA-256 hashed single-use reset tokens with expiration.
16. **`system_settings`** & **`announcements`**: Configurable platform defaults and admin notices.
17. **`schema_migrations`**: Ordered migration tracking.

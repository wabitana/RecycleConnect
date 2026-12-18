# Database Design — Neon PostgreSQL

## Schema Overview

The schema (`database/schema.sql`, `database/migrations/`, and `backend/src/main/resources/db/migrations/`) defines 34 normalized relational tables across migrations V1, V2, and V3 using `TIMESTAMPTZ` for timestamps, `NUMERIC(14,3)` for quantities, `NUMERIC(14,2)` for prices, foreign keys, check constraints, and search indexes.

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

### Circular Ecosystem Tables (V3 Migration)

18. **`material_passports`**: Digital Resource Passports linked to materials (`passport_code`, `origin_source`, `composition_details`, `contamination_level`, `deconstructability_score`, `hazardous_free`, CO₂/water/energy estimates).
19. **`wanted_requests`** & **`wanted_offers`**: Reverse RFQ buyer tenders (`frequency`, `required_quantity`, `target_price`) and supplier response offers.
20. **`saved_materials`** & **`saved_searches`**: User watchlists and persistent supply alert criteria.
21. **`price_benchmarks`**: Regional commodity min/avg/max spot price index and trends (`UP`, `DOWN`, `STABLE`).
22. **`company_branches`** & **`company_fleet_vehicles`**: Verified recycling company MRF locations, intake capacities, and collection vehicles (`COMPACTOR`, `FLATBED_TRUCK`, `VAN`, `TRICYCLE`, `ROLL_OFF`).
23. **`pickup_schedules`**: Recurring (`ONCE`, `WEEKLY`, `BIWEEKLY`, `MONTHLY`) pickup schedules with route sequencing (`route_order`).
24. **`collection_manifests`**: Chain-of-custody E-Manifests auto-created on request acceptance, capturing `handoff_code`, GPS `pickup_coordinates`, safety checks, and weighbridge gross/tare/net weights & inspection grade.
25. **`counter_offers`**: Request-scoped price/quantity negotiation history between owners and collectors/companies.
26. **`impact_certificates`** & **`eco_reward_ledger`**: Verified ESG environmental savings certificates and gamified Eco-Points awards issued atomically upon `COMPLETED` collections.
27. **`api_webhooks`**: Outbound ERP integration endpoints for verified recycling companies and admins.
28. **`support_tickets`**: User support and dispute/operations helpdesk tickets with admin responses.

### Email Verification, 2FA & Contact Messaging (V4 Migration)

29. **`users` columns**: Added `two_factor_enabled` and `email_notifications_enabled`.
30. **`email_verification_tokens`**: SHA-256 hashed verification tokens and 6-digit OTP codes (`expires_at`, `verified_at`).
31. **`two_factor_challenges`**: Email 2FA login challenge sessions (`challenge_token_hash`, `otp_hash`, `attempts`, `expires_at`).
32. **`contact_messages`**: Public Contact Us submissions and administrator email replies (`NEW`, `REPLIED`, `CLOSED`).
33. **`email_logs`**: Delivery audit trail (`SENT`, `SKIPPED_DISABLED`, `FAILED`) across all transactional and notification emails.

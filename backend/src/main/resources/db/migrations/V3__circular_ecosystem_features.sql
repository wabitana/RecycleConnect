-- Migration V3: Circular Economy Ecosystem Features
-- Adds Digital Resource Passports, Reverse RFQs (Wanted Requests & Offers), Watchlist, Saved Searches,
-- Commodity Price Benchmarks, Recurring Pickup Schedules, Digital E-Manifests & Weighbridge Tickets,
-- ESG Impact Certificates, Counter-Offer Negotiations, Company Fleet & Branches, Eco-Points, Webhooks, and Support Tickets.

CREATE TABLE IF NOT EXISTS material_passports (
    id BIGSERIAL PRIMARY KEY,
    material_id BIGINT NOT NULL UNIQUE REFERENCES materials(id) ON DELETE CASCADE,
    passport_code VARCHAR(80) NOT NULL UNIQUE,
    origin_source VARCHAR(180) NOT NULL,
    composition_details TEXT NOT NULL,
    contamination_level VARCHAR(40) NOT NULL DEFAULT 'LOW'
        CHECK (contamination_level IN ('NONE', 'LOW', 'MODERATE', 'HIGH')),
    deconstructability_score INT NOT NULL DEFAULT 80 CHECK (deconstructability_score >= 0 AND deconstructability_score <= 100),
    hazardous_free BOOLEAN NOT NULL DEFAULT TRUE,
    estimated_co2_saved_kg NUMERIC(14, 2) NOT NULL DEFAULT 0,
    estimated_water_saved_l NUMERIC(14, 2) NOT NULL DEFAULT 0,
    estimated_energy_saved_kwh NUMERIC(14, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS wanted_requests (
    id BIGSERIAL PRIMARY KEY,
    requester_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company_id BIGINT REFERENCES companies(id),
    category_id BIGINT NOT NULL REFERENCES material_categories(id),
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    required_quantity NUMERIC(14, 3) NOT NULL CHECK (required_quantity > 0),
    unit VARCHAR(40) NOT NULL DEFAULT 'kg',
    target_price NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (target_price >= 0),
    currency VARCHAR(10) NOT NULL DEFAULT 'ETB',
    city VARCHAR(100) NOT NULL,
    preferred_quality VARCHAR(40) NOT NULL DEFAULT 'MEDIUM',
    frequency VARCHAR(30) NOT NULL DEFAULT 'ONE_TIME'
        CHECK (frequency IN ('ONE_TIME', 'WEEKLY', 'BIWEEKLY', 'MONTHLY')),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'MATCHED', 'CLOSED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS wanted_offers (
    id BIGSERIAL PRIMARY KEY,
    wanted_request_id BIGINT NOT NULL REFERENCES wanted_requests(id) ON DELETE CASCADE,
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    material_id BIGINT REFERENCES materials(id),
    offered_quantity NUMERIC(14, 3) NOT NULL CHECK (offered_quantity > 0),
    unit_price NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
    currency VARCHAR(10) NOT NULL DEFAULT 'ETB',
    message TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS saved_materials (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    material_id BIGINT NOT NULL REFERENCES materials(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, material_id)
);

CREATE TABLE IF NOT EXISTS saved_searches (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    keyword VARCHAR(150),
    category_id BIGINT REFERENCES material_categories(id),
    city VARCHAR(100),
    min_quantity NUMERIC(14, 3),
    max_price NUMERIC(14, 2),
    notify_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS price_benchmarks (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES material_categories(id) ON DELETE CASCADE,
    city VARCHAR(100) NOT NULL DEFAULT 'Addis Ababa',
    grade VARCHAR(40) NOT NULL DEFAULT 'HIGH',
    min_price NUMERIC(14, 2) NOT NULL CHECK (min_price >= 0),
    avg_price NUMERIC(14, 2) NOT NULL CHECK (avg_price >= 0),
    max_price NUMERIC(14, 2) NOT NULL CHECK (max_price >= 0),
    currency VARCHAR(10) NOT NULL DEFAULT 'ETB',
    unit VARCHAR(30) NOT NULL DEFAULT 'kg',
    trend VARCHAR(20) NOT NULL DEFAULT 'STABLE' CHECK (trend IN ('UP', 'DOWN', 'STABLE')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (category_id, city, grade)
);

CREATE TABLE IF NOT EXISTS company_branches (
    id BIGSERIAL PRIMARY KEY,
    company_id BIGINT NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    branch_name VARCHAR(150) NOT NULL,
    city VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(40),
    intake_capacity_tons NUMERIC(10, 2) NOT NULL DEFAULT 50,
    operating_hours VARCHAR(120) DEFAULT 'Mon-Sat 08:00-17:00',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS company_fleet_vehicles (
    id BIGSERIAL PRIMARY KEY,
    company_id BIGINT NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    vehicle_name VARCHAR(120) NOT NULL,
    plate_number VARCHAR(50) NOT NULL,
    vehicle_type VARCHAR(60) NOT NULL DEFAULT 'FLATBED_TRUCK',
    capacity_kg NUMERIC(12, 2) NOT NULL CHECK (capacity_kg > 0),
    driver_name VARCHAR(120),
    driver_phone VARCHAR(40),
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE'
        CHECK (status IN ('AVAILABLE', 'ON_ROUTE', 'MAINTENANCE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pickup_schedules (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    collector_id BIGINT REFERENCES users(id),
    company_id BIGINT REFERENCES companies(id),
    vehicle_id BIGINT REFERENCES company_fleet_vehicles(id),
    category_id BIGINT NOT NULL REFERENCES material_categories(id),
    title VARCHAR(180) NOT NULL,
    frequency VARCHAR(30) NOT NULL DEFAULT 'WEEKLY'
        CHECK (frequency IN ('ONCE', 'WEEKLY', 'BIWEEKLY', 'MONTHLY')),
    preferred_day VARCHAR(30) NOT NULL DEFAULT 'MONDAY',
    time_window VARCHAR(60) NOT NULL DEFAULT '09:00 - 12:00',
    city VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    estimated_quantity NUMERIC(14, 3) NOT NULL CHECK (estimated_quantity > 0),
    unit VARCHAR(30) NOT NULL DEFAULT 'kg',
    route_order INT NOT NULL DEFAULT 1,
    next_pickup_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS collection_manifests (
    id BIGSERIAL PRIMARY KEY,
    request_id BIGINT NOT NULL UNIQUE REFERENCES material_requests(id) ON DELETE CASCADE,
    manifest_number VARCHAR(80) NOT NULL UNIQUE,
    handoff_code VARCHAR(20) NOT NULL,
    vehicle_id BIGINT REFERENCES company_fleet_vehicles(id),
    driver_name VARCHAR(120),
    gross_weight_kg NUMERIC(14, 3) DEFAULT 0,
    tare_weight_kg NUMERIC(14, 3) DEFAULT 0,
    net_weight_kg NUMERIC(14, 3) DEFAULT 0,
    contamination_percent NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (contamination_percent >= 0 AND contamination_percent <= 100),
    inspection_grade VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (inspection_grade IN ('PENDING', 'GRADE_A', 'GRADE_B', 'GRADE_C', 'REJECTED')),
    safety_checklist_passed BOOLEAN NOT NULL DEFAULT FALSE,
    inspection_notes TEXT,
    pickup_coordinates VARCHAR(80),
    owner_signed_at TIMESTAMPTZ,
    collector_signed_at TIMESTAMPTZ,
    facility_weighed_at TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED'
        CHECK (status IN ('ISSUED', 'IN_TRANSIT', 'WEIGHED', 'VERIFIED', 'DISPUTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS counter_offers (
    id BIGSERIAL PRIMARY KEY,
    request_id BIGINT NOT NULL REFERENCES material_requests(id) ON DELETE CASCADE,
    proposer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    proposed_price NUMERIC(14, 2) NOT NULL CHECK (proposed_price >= 0),
    proposed_quantity NUMERIC(14, 3) NOT NULL CHECK (proposed_quantity > 0),
    note TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_certificates (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    transaction_id BIGINT NOT NULL REFERENCES transactions(id) ON DELETE CASCADE,
    certificate_code VARCHAR(80) NOT NULL UNIQUE,
    material_category VARCHAR(100) NOT NULL,
    diverted_kg NUMERIC(14, 3) NOT NULL CHECK (diverted_kg > 0),
    co2_saved_kg NUMERIC(14, 2) NOT NULL DEFAULT 0,
    water_saved_l NUMERIC(14, 2) NOT NULL DEFAULT 0,
    energy_saved_kwh NUMERIC(14, 2) NOT NULL DEFAULT 0,
    carbon_credits_earned NUMERIC(10, 4) NOT NULL DEFAULT 0,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS eco_reward_ledger (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    points INT NOT NULL,
    action_type VARCHAR(60) NOT NULL,
    description VARCHAR(255) NOT NULL,
    reference_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS api_webhooks (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company_id BIGINT REFERENCES companies(id) ON DELETE CASCADE,
    target_url VARCHAR(500) NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    secret_hint VARCHAR(40),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_triggered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS support_tickets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject VARCHAR(200) NOT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'GENERAL',
    priority VARCHAR(30) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    description TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    admin_reply TEXT,
    resolved_by BIGINT REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Seed initial Ethiopian Commodity Spot Price Benchmarks (ETB/kg)
INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Addis Ababa', 'HIGH', 35.00, 44.00, 52.00, 'ETB', 'kg', 'UP'
FROM material_categories WHERE slug = 'plastic'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Addis Ababa', 'MEDIUM', 14.00, 19.50, 25.00, 'ETB', 'kg', 'STABLE'
FROM material_categories WHERE slug = 'paper-and-cardboard'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Addis Ababa', 'HIGH', 10.00, 15.00, 21.00, 'ETB', 'kg', 'STABLE'
FROM material_categories WHERE slug = 'glass'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Addis Ababa', 'INDUSTRIAL_GRADE', 120.00, 148.00, 175.00, 'ETB', 'kg', 'UP'
FROM material_categories WHERE slug = 'metal'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Addis Ababa', 'MIXED', 65.00, 95.00, 130.00, 'ETB', 'kg', 'UP'
FROM material_categories WHERE slug = 'electronic-waste'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Adama', 'MEDIUM', 16.00, 22.00, 28.00, 'ETB', 'kg', 'STABLE'
FROM material_categories WHERE slug = 'rubber'
ON CONFLICT (category_id, city, grade) DO NOTHING;

INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, unit, trend)
SELECT id, 'Hawassa', 'MEDIUM', 20.00, 28.00, 36.00, 'ETB', 'kg', 'UP'
FROM material_categories WHERE slug = 'textile'
ON CONFLICT (category_id, city, grade) DO NOTHING;

CREATE INDEX IF NOT EXISTS idx_wanted_requests_status ON wanted_requests(status, city);
CREATE INDEX IF NOT EXISTS idx_wanted_offers_wanted ON wanted_offers(wanted_request_id);
CREATE INDEX IF NOT EXISTS idx_saved_materials_user ON saved_materials(user_id);
CREATE INDEX IF NOT EXISTS idx_pickup_schedules_owner ON pickup_schedules(owner_id);
CREATE INDEX IF NOT EXISTS idx_manifests_status ON collection_manifests(status);
CREATE INDEX IF NOT EXISTS idx_impact_certs_user ON impact_certificates(user_id);
CREATE INDEX IF NOT EXISTS idx_eco_ledger_user ON eco_reward_ledger(user_id);
CREATE INDEX IF NOT EXISTS idx_support_tickets_status ON support_tickets(status);

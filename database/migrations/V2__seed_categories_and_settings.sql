-- Migration V2: Seed default roles, material categories, and system settings

INSERT INTO roles (name, description) VALUES
    ('MATERIAL_OWNER', 'Individuals, households, or businesses listing recyclable materials'),
    ('INDIVIDUAL_COLLECTOR', 'Independent collectors discovering and requesting recyclable materials'),
    ('RECYCLING_COMPANY', 'Registered organizations collecting and processing recyclable materials in bulk'),
    ('ADMIN', 'Platform administrator overseeing users, companies, listings, and operations')
ON CONFLICT (name) DO NOTHING;

INSERT INTO material_categories (name, slug, description, icon_name, is_active) VALUES
    ('Plastic', 'plastic', 'PET bottles, HDPE containers, PP, LDPE film, and industrial plastic scrap', 'Recycle', TRUE),
    ('Paper and Cardboard', 'paper-and-cardboard', 'Corrugated cardboard, office paper, newspapers, and packaging cartons', 'FileText', TRUE),
    ('Glass', 'glass', 'Clear, green, and amber glass bottles and industrial cullet', 'Wine', TRUE),
    ('Metal', 'metal', 'Aluminum cans, scrap steel, iron, copper, and brass materials', 'Wrench', TRUE),
    ('Electronic Waste', 'electronic-waste', 'Discarded electronics, circuit boards, cables, and IT hardware', 'Cpu', TRUE),
    ('Rubber', 'rubber', 'Used tires, industrial rubber offcuts, and crumb rubber', 'Disc', TRUE),
    ('Textile', 'textile', 'Cotton offcuts, garment factory scraps, and reusable fabric waste', 'Shirt', TRUE),
    ('Organic Recyclable Materials', 'organic-recyclable-materials', 'Compostable agricultural residue, food processing waste, and biomass', 'Leaf', TRUE),
    ('Other Recyclable Materials', 'other-recyclable-materials', 'Wood pallets, composite packaging, and specialized recoverable materials', 'Package', TRUE)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
    ('platform.name', 'RecycleConnect', 'Public display name of the platform'),
    ('platform.default_currency', 'ETB', 'Default marketplace currency'),
    ('platform.supported_currencies', 'ETB,USD,EUR', 'Supported currencies for listings and transactions'),
    ('platform.default_country', 'Ethiopia', 'Primary operating market'),
    ('platform.require_company_verification_for_bulk', 'true', 'Require VERIFIED status before companies can submit requests')
ON CONFLICT (setting_key) DO NOTHING;

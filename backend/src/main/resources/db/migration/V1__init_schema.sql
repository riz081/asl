CREATE TABLE vehicles (
    id BIGSERIAL PRIMARY KEY,
    plate_number VARCHAR(32) NOT NULL UNIQUE,
    type VARCHAR(32) NOT NULL,
    brand VARCHAR(64) NOT NULL,
    model VARCHAR(64) NOT NULL,
    year INTEGER NOT NULL
);

CREATE TABLE inspections (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL REFERENCES vehicles(id),
    client_id UUID UNIQUE,
    inspector_name VARCHAR(120) NOT NULL,
    has_key BOOLEAN NOT NULL,
    status VARCHAR(20) NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE inspection_items (
    id BIGSERIAL PRIMARY KEY,
    inspection_id BIGINT NOT NULL REFERENCES inspections(id) ON DELETE CASCADE,
    point_code VARCHAR(64) NOT NULL,
    condition VARCHAR(32) NOT NULL,
    note TEXT,
    photo_refs JSONB NOT NULL DEFAULT '[]'::jsonb,
    CONSTRAINT uq_inspection_items_inspection_point UNIQUE (inspection_id, point_code)
);

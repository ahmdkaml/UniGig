CREATE TABLE deliveries (
    id BIGSERIAL PRIMARY KEY,
    gig_id BIGINT NOT NULL REFERENCES gigs(id) ON DELETE CASCADE,
    note TEXT NOT NULL,
    link TEXT,
    file_name VARCHAR(255),
    file_data BYTEA,
    review_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_deliveries_gig_created ON deliveries(gig_id, id DESC);

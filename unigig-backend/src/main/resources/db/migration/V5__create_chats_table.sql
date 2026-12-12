-- 1. Link an assigned freelancer directly on the gig once the client clicks "Assign"
ALTER TABLE gigs
    ADD COLUMN assigned_freelancer_id BIGINT NULL REFERENCES users(id) ON DELETE SET NULL;

CREATE INDEX idx_gigs_assigned_freelancer_id ON gigs(assigned_freelancer_id);

-- 2. One private thread per (gig, freelancer) pair (client is already known via gigs.client_id)
CREATE TABLE chat_threads (
    id              BIGSERIAL PRIMARY KEY,
    gig_id          BIGINT NOT NULL REFERENCES gigs(id) ON DELETE CASCADE,
    freelancer_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    freelancer_name VARCHAR(255) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN | CLOSED
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_chat_thread_gig_freelancer UNIQUE (gig_id, freelancer_id)
);

-- 3. GitHub-style unified timeline: normal messages + system events (assigned, status changed, etc.)
CREATE TABLE chat_messages (
    id              BIGSERIAL PRIMARY KEY,
    thread_id       BIGINT NOT NULL REFERENCES chat_threads(id) ON DELETE CASCADE,
    sender_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body            TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_chat_threads_gig_id ON chat_threads(gig_id);
CREATE INDEX idx_chat_threads_freelancer_id ON chat_threads(freelancer_id);
CREATE INDEX idx_chat_messages_thread_id_created ON chat_messages(thread_id, created_at);

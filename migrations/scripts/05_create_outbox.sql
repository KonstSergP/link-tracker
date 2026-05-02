-- liquibase formatted sql

-- changeset konstantin:5
CREATE TABLE outbox_messages
(
    id         BIGSERIAL PRIMARY KEY,
    payload    TEXT NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_outbox_status ON outbox_messages (status);

-- liquibase formatted sql

-- changeset konstantin:2
CREATE TABLE links
(
    id              BIGSERIAL PRIMARY KEY,
    url             VARCHAR(2048) UNIQUE NOT NULL,
    last_updated_at TIMESTAMP WITH TIME ZONE,
    last_checked_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_link_url ON links USING hash (url);

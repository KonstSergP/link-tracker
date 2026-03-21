-- liquibase formatted sql

-- changeset konstantin:2
CREATE INDEX idx_chat_link_chat_id ON link_chat (chat_id);

CREATE INDEX idx_chat_link_link_id ON link_chat (link_id);

CREATE INDEX idx_link_url ON links USING hash (url);

-- liquibase formatted sql

-- changeset konstantin:3
CREATE TABLE link_chat
(
    id      BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    link_id BIGINT NOT NULL,

    FOREIGN KEY (chat_id) REFERENCES chats (id) ON DELETE CASCADE,
    FOREIGN KEY (link_id) REFERENCES links (id) ON DELETE CASCADE,
    UNIQUE (chat_id, link_id)
);

CREATE INDEX idx_chat_link_chat_id ON link_chat (chat_id);

CREATE INDEX idx_chat_link_link_id ON link_chat (link_id);

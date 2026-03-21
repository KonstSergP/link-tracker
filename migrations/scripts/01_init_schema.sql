-- liquibase formatted sql

-- changeset konstantin:1
CREATE TABLE chats
(
    id BIGINT PRIMARY KEY
);

CREATE TABLE links
(
    id              BIGSERIAL PRIMARY KEY,
    url             VARCHAR(2048) UNIQUE NOT NULL,
    last_updated_at TIMESTAMP WITH TIME ZONE,
    last_checked_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE link_chat
(
    id      BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    link_id BIGINT NOT NULL,

    FOREIGN KEY (chat_id) REFERENCES chats (id) ON DELETE CASCADE,
    FOREIGN KEY (link_id) REFERENCES links (id) ON DELETE CASCADE,
    UNIQUE (chat_id, link_id)
);

CREATE TABLE tags
(
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) UNIQUE NOT NULL
);

CREATE TABLE link_tag
(
    link_chat_id BIGINT NOT NULL,
    tag_id       BIGINT NOT NULL,

    PRIMARY KEY (link_chat_id, tag_id),

    FOREIGN KEY (link_chat_id) REFERENCES link_chat (id) ON DELETE CASCADE,
    FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
);

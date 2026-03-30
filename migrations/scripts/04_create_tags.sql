-- liquibase formatted sql

-- changeset konstantin:4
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

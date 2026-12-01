CREATE TABLE conversations (
    id          UUID         PRIMARY KEY,
    title       VARCHAR(120) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE messages (
    id               UUID          PRIMARY KEY,
    conversation_id  UUID          NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    role             VARCHAR(20)   NOT NULL,
    content          VARCHAR(10000) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_messages_conversation ON messages (conversation_id, created_at);

CREATE TABLE faq_entries (
    id          UUID          PRIMARY KEY,
    question    VARCHAR(255)  NOT NULL,
    answer      VARCHAR(4000) NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL
);

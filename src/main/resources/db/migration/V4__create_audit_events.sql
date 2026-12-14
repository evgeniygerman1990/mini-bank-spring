CREATE TABLE audit_events (
                                            id BIGSERIAL PRIMARY KEY,
                                            event_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    account_number VARCHAR(50),
    message TEXT NOT NULL,
    success BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL
    );
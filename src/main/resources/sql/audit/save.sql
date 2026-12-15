INSERT INTO audit_events (
    event_type,
    entity_type,
    entity_id,
    account_number,
    message,
    success,
    created_at
)
VALUES (
           :eventType,
           :entityType,
           :entityId,
           :accountNumber,
           :message,
           :success,
           :createdAt
       );
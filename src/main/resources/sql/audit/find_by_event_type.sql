SELECT *
FROM audit_events
WHERE event_type = :eventType
ORDER BY created_at DESC, id DESC
    LIMIT :limit
OFFSET :offset;
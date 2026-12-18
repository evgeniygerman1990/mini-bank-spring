SELECT COUNT(*)
FROM audit_events
WHERE event_type = :eventType;
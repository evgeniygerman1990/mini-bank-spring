SELECT *
FROM audit_events
WHERE success = FALSE
ORDER BY created_at DESC, id DESC;
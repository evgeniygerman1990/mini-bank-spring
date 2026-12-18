SELECT *
FROM audit_events
WHERE account_number = :accountNumber
ORDER BY created_at DESC, id DESC;
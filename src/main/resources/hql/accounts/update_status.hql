UPDATE Account a
SET a.status = :status,
    a.closedAt = CASE
        WHEN :status = :closedStatus THEN COALESCE(a.closedAt, instant)
        ELSE a.closedAt
    END
WHERE a.id = :accountId
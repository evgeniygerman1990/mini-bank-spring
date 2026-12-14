WITH locked_account AS (
    SELECT id, account_number, status, balance FROM accounts WHERE id = :accountId FOR UPDATE
    ), updated AS (
                    UPDATE accounts a
                    SET status = :status,
                        closed_at = CASE
                            WHEN :status = 'CLOSED' THEN COALESCE(a.closed_at, CURRENT_TIMESTAMP)
                            ELSE a.closed_at
                        END
                    FROM locked_account before
                    WHERE a.id = before.id
                      AND (before.status <> 'CLOSED' OR :status = 'CLOSED')
                      AND (:status <> 'CLOSED' OR before.status = 'CLOSED' OR before.balance = 0)
                    RETURNING a.id
                )
SELECT before.account_number, before.status, before.balance, updated.id IS NOT NULL AS applied
FROM locked_account before
LEFT JOIN updated ON updated.id = before.id;
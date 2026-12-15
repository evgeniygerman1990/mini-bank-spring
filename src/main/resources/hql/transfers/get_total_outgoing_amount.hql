SELECT COALESCE(SUM(t.amount), 0)
                FROM Transfer t
                WHERE t.fromAccount.id = :accountId
                  AND t.status = :status
SELECT COALESCE(SUM(t.amount), 0)
FROM transfers t
WHERE t.to_account_id = :accountId
  AND t.status = 'SUCCESS';
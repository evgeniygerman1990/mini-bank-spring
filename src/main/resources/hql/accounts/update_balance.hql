UPDATE Account a
SET a.balance = :newBalance
WHERE a.id = :accountId
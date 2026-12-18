UPDATE accounts a
SET balance = :balance
WHERE a.id = :id;
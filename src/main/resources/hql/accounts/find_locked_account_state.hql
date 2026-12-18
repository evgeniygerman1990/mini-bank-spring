SELECT a.status, a.balance, a.accountNumber
FROM Account a
WHERE a.id = :accountId
SELECT c.full_name,
       COUNT(a.id) AS account_count,
       COALESCE(SUM(a.balance), 0) AS total_balance,
       ROUND(COALESCE(AVG(a.balance), 0), 2) AS average_balance
FROM clients c
         LEFT JOIN accounts a
                   ON a.client_id = c.id
GROUP BY c.id, c.full_name
HAVING COALESCE(SUM(a.balance), 0) > :minTotalBalance;
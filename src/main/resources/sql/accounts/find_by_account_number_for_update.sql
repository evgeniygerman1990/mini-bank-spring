SELECT a.*,
       c.id AS client_id_result,
       c.full_name,
       c.phone,
       c.created_at AS client_created_at
FROM accounts a
JOIN clients c ON a.client_id = c.id
WHERE a.account_number = :accountNumber
FOR UPDATE OF a;
SELECT a.*,
       c.id AS client_id_result,
       c.full_name, c.phone,
       c.created_at AS client_created_at
FROM accounts a
         JOIN clients c
              ON a.client_id = c.id
WHERE EXISTS (
    SELECT 1
    FROM transfers t
    WHERE t.from_account_id = a.id
       OR t.to_account_id = a.id);
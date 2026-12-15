SELECT t.*,
       fa.account_number AS from_account_number,
       ta.account_number AS to_account_number,
       fc.full_name AS from_client_name,
       tc.full_name AS to_client_name,
       fa.currency AS from_currency,
       fa.balance AS from_balance,
       fa.status AS from_status,
       fa.opened_at AS from_opened_at,
       fa.closed_at AS from_closed_at,
       fc.id AS from_client_id,
       fc.phone AS from_client_phone,
       fc.created_at AS from_client_created_at,
       ta.currency AS to_currency,
       ta.balance AS to_balance,
       ta.status AS to_status,
       ta.opened_at AS to_opened_at,
       ta.closed_at AS to_closed_at,
       tc.id AS to_client_id,
       tc.phone AS to_client_phone,
       tc.created_at AS to_client_created_at
FROM transfers t
         JOIN accounts fa
              ON t.from_account_id = fa.id
         JOIN accounts ta
              ON t.to_account_id = ta.id
         JOIN clients fc
              ON fa.client_id = fc.id
         JOIN clients tc
              ON ta.client_id = tc.id
WHERE t.to_account_id = :accountId
   OR t.from_account_id = :accountId
ORDER BY created_at DESC
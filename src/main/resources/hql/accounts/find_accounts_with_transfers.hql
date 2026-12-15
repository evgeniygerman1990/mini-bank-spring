FROM Account a
                JOIN FETCH a.client
                WHERE EXISTS (
                      SELECT 1
                      FROM Transfer t
                      WHERE t.fromAccount.id = a.id
                      OR t.toAccount.id = a.id
                      )
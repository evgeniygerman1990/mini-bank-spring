FROM Account a
                JOIN FETCH a.client
                WHERE a.currency = :currency
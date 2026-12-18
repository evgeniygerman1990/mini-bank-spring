FROM Account a
                JOIN FETCH a.client
                WHERE a.status = :status
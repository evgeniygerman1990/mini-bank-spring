FROM Account a
                JOIN FETCH a.client
                WHERE a.client.id = :clientId
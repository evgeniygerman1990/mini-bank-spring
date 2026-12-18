SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.fromAccount.id = :accountId
                ORDER BY t.createdAt DESC
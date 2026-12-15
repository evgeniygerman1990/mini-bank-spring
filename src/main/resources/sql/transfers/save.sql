INSERT INTO transfers (
    from_account_id,
    to_account_id,
    amount,
    status,
    comment
)
VALUES (
           :fromAccountId,
           :toAccountId,
           :amount,
           :status,
           :comment
       )
    RETURNING id, created_at;
CREATE TABLE transfers (
                           id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           amount NUMERIC (19, 2) NOT NULL CHECK ( amount > 0 ),
                           status VARCHAR NOT NULL CHECK ( status IN ('CREATED', 'SUCCESS', 'FAILED')),
                           comment VARCHAR(255),
                           created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           from_account_id BIGINT NOT NULL,
                           to_account_id BIGINT NOT NULL,
                           CONSTRAINT chk_different_accounts
                               CHECK (from_account_id <> to_account_id),
                           FOREIGN KEY (from_account_id) REFERENCES accounts(id),
                           FOREIGN KEY (to_account_id) REFERENCES accounts(id)
);
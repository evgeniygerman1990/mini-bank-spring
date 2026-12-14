CREATE TABLE clients (
                         id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         full_name VARCHAR(100) NOT NULL,
                         phone VARCHAR(15) NOT NULL,
                         created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
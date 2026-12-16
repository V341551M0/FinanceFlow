CREATE TABLE statement_import_logs (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    account_id              BIGINT        NOT NULL REFERENCES financial_accounts(id) ON DELETE CASCADE,
    filename                VARCHAR(255)  NOT NULL,
    format                  VARCHAR(20)   NOT NULL,
    total_rows              INT           NOT NULL DEFAULT 0,
    imported_count          INT           NOT NULL DEFAULT 0,
    duplicate_count         INT           NOT NULL DEFAULT 0,
    invalid_count           INT           NOT NULL DEFAULT 0,
    declared_final_balance  NUMERIC(19,2),
    resulting_balance       NUMERIC(19,2),
    reconciled              BOOLEAN       NOT NULL DEFAULT TRUE,
    status                  VARCHAR(20)   NOT NULL DEFAULT 'COMPLETED'
        CHECK (status IN ('COMPLETED', 'PARTIAL', 'FAILED')),
    error_message           VARCHAR(500),
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_import_logs_user_date ON statement_import_logs(user_id, created_at DESC);
CREATE INDEX idx_import_logs_account   ON statement_import_logs(account_id, created_at DESC);

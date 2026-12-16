CREATE TABLE users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(100) NOT NULL,
    full_name   VARCHAR(100) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'USER'))
);

CREATE TABLE assets (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    category    VARCHAR(50)  NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT pk_assets PRIMARY KEY (id),
    CONSTRAINT uk_assets_code UNIQUE (code),
    CONSTRAINT chk_assets_status CHECK (status IN ('AVAILABLE', 'UNAVAILABLE'))
);

CREATE TABLE loan_requests (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    asset_id     BIGINT       NOT NULL,
    borrow_date  DATE         NOT NULL,
    return_date  DATE         NOT NULL,
    purpose      VARCHAR(255) NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    admin_note   VARCHAR(255) NULL,
    decided_by   BIGINT       NULL,
    decided_at   DATETIME(6)  NULL,
    returned_at  DATETIME(6)  NULL,
    created_at   DATETIME(6)  NOT NULL,
    CONSTRAINT pk_loan_requests PRIMARY KEY (id),
    CONSTRAINT fk_loan_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_loan_asset FOREIGN KEY (asset_id) REFERENCES assets (id),
    CONSTRAINT fk_loan_decided_by FOREIGN KEY (decided_by) REFERENCES users (id),
    CONSTRAINT chk_loan_dates CHECK (return_date >= borrow_date),
    CONSTRAINT chk_loan_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RETURNED'))
);

-- Mendukung query bentrok tanggal per aset.
CREATE INDEX idx_loan_asset_status_dates ON loan_requests (asset_id, status, borrow_date, return_date);
-- Mendukung riwayat milik user.
CREATE INDEX idx_loan_user_created ON loan_requests (user_id, created_at);

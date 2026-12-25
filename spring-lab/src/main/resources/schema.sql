-- spring-lab 建表脚本（H2 内存库，Spring Boot sql.init 在启动时执行）
-- 注意：表名用 account 而非 user（user 是 H2 保留字）
DROP TABLE IF EXISTS account;

CREATE TABLE account (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)   NOT NULL,
    balance     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS ledger;

CREATE TABLE ledger (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT        NOT NULL,
    amount      NUMERIC(12, 2) NOT NULL,
    note        VARCHAR(100),
    create_time TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

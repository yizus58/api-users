-- Applied on startup by spring.sql.init (mode=always). Idempotent: same DDL the app used to run by hand.
CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(255) PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS mall_centers (
    id VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255),
    address VARCHAR(255),
    capacity_locals BIGINT,
    user_id VARCHAR(255),
    FOREIGN KEY (user_id) REFERENCES users(id)
);

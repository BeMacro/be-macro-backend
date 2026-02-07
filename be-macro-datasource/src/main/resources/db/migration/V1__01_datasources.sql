-- Datasources (SCM connections)
CREATE TABLE datasources (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    name VARCHAR(255) NOT NULL,
    scm_type VARCHAR(50) NOT NULL,
    url VARCHAR(500),
    description VARCHAR(1000),
    status VARCHAR(20) NOT NULL,
    credentials_json TEXT,
    last_sync_at TIMESTAMP,
    addon_id VARCHAR(50)
);

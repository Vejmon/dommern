#!/bin/bash
set -e

# Create database if it doesn't exist
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<EOSQL
SELECT 'CREATE DATABASE dommern'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'dommern')\gexec
EOSQL

# Switch to the new database and create users
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname dommern \
  -v flyway_pw="$FLYWAY_PASSWORD" \
  -v api_pw="$DB_USER_PASSWORD" <<EOSQL
CREATE USER dommern_api_flyway WITH PASSWORD :'flyway_pw';
GRANT ALL ON SCHEMA public TO dommern_api_flyway;

CREATE USER dommern_api_user WITH PASSWORD :'api_pw';
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO dommern_api_user;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO dommern_api_user;
ALTER DEFAULT PRIVILEGES
    FOR USER dommern_api_flyway
    IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES
    TO dommern_api_user;
EOSQL
-- Creates the least-privilege role the application connects as.
--
-- Run once against the psisandbox database as the server administrator, after
-- the Bicep deployment. The application never connects as the administrator;
-- it uses psi_app, which can read and write its own schema but cannot manage
-- the server, create databases, or alter other roles.
--
--   psql "host=<server>.postgres.database.azure.com port=5432 dbname=psisandbox \
--         user=psiadmin sslmode=require" \
--        -v app_password="$AZURE_POSTGRES_APP_PASSWORD" \
--        -f infra/bootstrap-app-user.sql
--
-- Flyway runs as psi_app, so the role needs CREATE on the schema to apply
-- migrations.

\set ON_ERROR_STOP on

\if :{?app_password}
\else
\echo 'Required psql variable missing: app_password'
\quit
\endif

SELECT format('CREATE ROLE psi_app LOGIN PASSWORD %L', :'app_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'psi_app')
\gexec

SELECT format('ALTER ROLE psi_app PASSWORD %L', :'app_password')
\gexec

GRANT CONNECT ON DATABASE psisandbox TO psi_app;
GRANT USAGE, CREATE ON SCHEMA public TO psi_app;

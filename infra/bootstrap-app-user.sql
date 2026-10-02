-- Creates the least-privilege user the application connects as.
--
-- Run once against the psisandbox database as the server administrator, after
-- the Bicep deployment. The application never connects as the administrator;
-- it uses psi_app, a contained database user that can read, write and evolve
-- its own schema but cannot manage the server, other databases or logins.
--
--   SQLCMDPASSWORD="$AZURE_SQL_ADMIN_PASSWORD" sqlcmd \
--     -S tcp:<server>.database.windows.net,1433 -d psisandbox -U psiadmin -N -l 60 \
--     -v app_password="$AZURE_SQL_APP_PASSWORD" \
--     -i infra/bootstrap-app-user.sql
--
-- Flyway runs as psi_app, so the user needs db_ddladmin to apply migrations.
-- The password must not contain a single quote.

SET NOCOUNT ON;

DECLARE @password NVARCHAR(128) = N'$(app_password)';
DECLARE @sql NVARCHAR(400) =
    CASE WHEN EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'psi_app')
         THEN N'ALTER' ELSE N'CREATE' END
    + N' USER psi_app WITH PASSWORD = ' + QUOTENAME(@password, N'''');

EXEC sp_executesql @sql;

ALTER ROLE db_datareader ADD MEMBER psi_app;
ALTER ROLE db_datawriter ADD MEMBER psi_app;
ALTER ROLE db_ddladmin ADD MEMBER psi_app;
GO

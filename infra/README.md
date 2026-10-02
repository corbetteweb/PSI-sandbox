# Azure sandbox infrastructure

This template creates the shared Azure resources used by branch deployments:

- Azure Container Apps environment
- Azure Container Registry (Standard; aligned with the new-account 12-month free grant)
- Log Analytics workspace
- Azure Database for PostgreSQL Flexible Server (Burstable)
- `psisandbox` PostgreSQL database

Container Apps themselves are created per Git branch by `.github/workflows/deploy-azure.yml`.

## Free-account profile

The sandbox is intentionally sized to fit the Azure Free Account allowances available to eligible new Azure customers:

- Container Registry uses the **Standard** SKU so it aligns with the 12-month free-account registry grant.
- PostgreSQL Flexible Server uses **Burstable B1ms**, **32 GB storage**, 7-day backup retention, no geo-redundant backup, and no high availability.
- Container Apps are created with **0 minimum replicas** and **1 maximum replica**, allowing the demo app to scale to zero when idle.
- Log Analytics keeps a modest **30-day retention** and the POC should remain well below normal free ingestion thresholds at demo traffic levels.

Free-account offers are eligibility- and time-limited. Before provisioning, confirm the subscription still has the expected benefits and use Azure Cost Management/budget alerts to avoid unintended charges.

## One-time provisioning

Authenticate with Azure CLI and choose the PSI-approved subscription, then create the shared resources with a stable deployment name:

```bash
az group create --name psisandbox-rg --location eastus

az deployment group create \
  --name psi-sandbox-shared \
  --resource-group psisandbox-rg \
  --template-file infra/main.bicep \
  --parameters postgresAdminPassword="$AZURE_POSTGRES_ADMIN_PASSWORD"
```

Use a PSI-approved region if `eastus` is not appropriate.

The deployment workflow reads resource names from the outputs of the named `psi-sandbox-shared` deployment instead of selecting an arbitrary first resource in the group.

### Create the application database role

The application does not connect as the server administrator. After the Bicep deployment, create the least-privilege `psi_app` role once, using the administrator credentials:

```bash
psql "host=<server>.postgres.database.azure.com port=5432 dbname=psisandbox user=psiadmin sslmode=require" \
  -v app_password="$AZURE_POSTGRES_APP_PASSWORD" \
  -f infra/bootstrap-app-user.sql
```

`psi_app` is granted `CONNECT` on the database and `USAGE, CREATE` on the `public` schema — enough for Flyway to apply migrations and for the application to read and write its own tables, but not to manage the server or other roles. The administrator password is needed only for this step and is never given to the running application.

## GitHub configuration

Configure these repository secrets:

- `AZURE_CLIENT_ID`
- `AZURE_TENANT_ID`
- `AZURE_SUBSCRIPTION_ID`
- `AZURE_POSTGRES_APP_PASSWORD`

The first three values should belong to an Azure federated identity/OIDC configuration authorized for the sandbox resource group. That identity pushes images to the registry, so it needs `AcrPush` (or a role that includes it) — the registry has no admin account to fall back on.

`AZURE_POSTGRES_APP_PASSWORD` is the password for the `psi_app` role, and must match the value passed to `bootstrap-app-user.sql`. The administrator password is **not** a repository secret: it is used only for the one-time Bicep deployment and role creation.

Optional repository variables:

- `AZURE_RESOURCE_GROUP` — defaults to `psisandbox-rg`
- `AZURE_DEPLOYMENT_NAME` — defaults to `psi-sandbox-shared`

## Deployment sequencing

Normal Azure deployment is triggered only after the `CI` workflow completes successfully for a branch push. A failing build/test run therefore cannot ship. Manual workflow dispatch remains available for an explicitly selected ref.

Until Azure credentials are configured, the deployment workflow reports that deployment is not configured and exits successfully; this preserves CI while making it explicit that no remote deployment occurred.

## Sandbox security boundaries

The first remote deployment deliberately optimizes for proving the PSPC-4 vertical slice, not for a production network model.

Now addressed:

- the registry has no admin account (`adminUserEnabled: false`); Container Apps pull with a user-assigned managed identity holding `AcrPull`, so no registry password exists for the workflow to handle;
- the application connects as the least-privilege `psi_app` role rather than the server administrator.

Still outstanding before reusing this pattern for production:

- PostgreSQL remains publicly reachable with the `0.0.0.0` "allow all Azure services" firewall rule, which spans every Azure tenant rather than only this subscription. Private networking (VNet integration plus a private endpoint) is the real fix.
- `/actuator/health` is reachable without authentication, though the Azure profile restricts it to a status with no details.

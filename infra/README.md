# Azure sandbox infrastructure

This template creates the shared Azure resources used by branch deployments:

- Azure Container Apps environment
- Azure Container Registry (Basic)
- Log Analytics workspace
- Azure Database for PostgreSQL Flexible Server (Burstable)
- `psisandbox` PostgreSQL database

Container Apps themselves are created per Git branch by `.github/workflows/deploy-azure.yml`.

## One-time provisioning

Authenticate with Azure CLI and choose the PSI-approved subscription, then:

```bash
az group create --name psisandbox-rg --location eastus

az deployment group create \
  --resource-group psisandbox-rg \
  --template-file infra/main.bicep \
  --parameters postgresAdminPassword="$AZURE_POSTGRES_ADMIN_PASSWORD"
```

Use a PSI-approved region if `eastus` is not appropriate.

## GitHub configuration

Configure these repository secrets:

- `AZURE_CLIENT_ID`
- `AZURE_TENANT_ID`
- `AZURE_SUBSCRIPTION_ID`
- `AZURE_POSTGRES_ADMIN_PASSWORD`

The first three values should belong to an Azure federated identity/OIDC configuration authorized for the sandbox resource group. The PostgreSQL secret must match the password used for the Bicep deployment.

Optional repository variable:

- `AZURE_RESOURCE_GROUP` — defaults to `psisandbox-rg`

When the credentials are absent, the Azure workflow deliberately reports that deployment is not configured and exits successfully; CI remains usable before cloud access is granted.

# Azure sandbox infrastructure

This template creates the shared Azure resources used by branch deployments:

- Azure Container Apps environment
- Azure Container Registry (Basic)
- Log Analytics workspace
- Azure Database for PostgreSQL Flexible Server (Burstable)
- `psisandbox` PostgreSQL database

Container Apps themselves are created per Git branch by `.github/workflows/deploy-azure.yml`.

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

## GitHub configuration

Configure these repository secrets:

- `AZURE_CLIENT_ID`
- `AZURE_TENANT_ID`
- `AZURE_SUBSCRIPTION_ID`
- `AZURE_POSTGRES_ADMIN_PASSWORD`

The first three values should belong to an Azure federated identity/OIDC configuration authorized for the sandbox resource group. The PostgreSQL secret must match the password used for the Bicep deployment.

Optional repository variables:

- `AZURE_RESOURCE_GROUP` — defaults to `psisandbox-rg`
- `AZURE_DEPLOYMENT_NAME` — defaults to `psi-sandbox-shared`

## Deployment sequencing

Normal Azure deployment is triggered only after the `CI` workflow completes successfully for a branch push. A failing build/test run therefore cannot ship. Manual workflow dispatch remains available for an explicitly selected ref.

Until Azure credentials are configured, the deployment workflow reports that deployment is not configured and exits successfully; this preserves CI while making it explicit that no remote deployment occurred.

## Sandbox security boundaries

The first remote deployment deliberately optimizes for proving the PSPC-4 vertical slice, not for a production network model. Two follow-up hardening items remain after the first successful Azure demo:

- replace ACR admin pull credentials with managed identity + `AcrPull`;
- replace broad PostgreSQL Azure-service reachability and application use of the server administrator with private networking and a least-privilege application identity.

The workflow masks the temporary ACR password immediately and never passes it through step outputs, but those two architecture changes should be completed before reusing this pattern for production.

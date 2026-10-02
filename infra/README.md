# Azure sandbox infrastructure

This template creates the shared Azure resources used by branch deployments:

- Azure Container Apps environment
- Azure Container Registry (Standard; aligned with the new-account 12-month free grant)
- Log Analytics workspace
- Azure SQL logical server with the `psisandbox` database on the **Azure SQL Database free offer**

Container Apps themselves are created per Git branch by `.github/workflows/deploy-azure.yml`.

## Free-account profile

The sandbox is intentionally sized to stay inside Azure free allowances:

- **Azure SQL Database free offer** — serverless General Purpose (`GP_S_Gen5`, 2 vCores max, 0.5 min) with `useFreeLimit: true`: 100,000 vCore-seconds and 32 GB of data per month, for the lifetime of the subscription. `freeLimitExhaustionBehavior: AutoPause` pauses the database for the rest of the month instead of billing once the allowance is used. It also auto-pauses after 60 idle minutes; the first connection after a pause is refused while it resumes, which is why the Azure profile sets Flyway `connect-retries`.
- Container Registry uses the **Standard** SKU so it aligns with the 12-month free-account registry grant.
- Container Apps are created with **0 minimum replicas** and **1 maximum replica**, so the demo app scales to zero and stays inside the monthly Consumption free grant.
- Log Analytics keeps a modest **30-day retention**, well below the free ingestion allowance at demo traffic levels.

Free-account offers are eligibility- and time-limited. A Free Trial subscription must be upgraded to pay-as-you-go before its 30 days end to keep the 12-month and always-free services; the spending limit stays on until you remove it. Use Azure Cost Management budget alerts to catch unintended charges.

### Why Azure SQL rather than PostgreSQL

The template originally used Azure Database for PostgreSQL Flexible Server (Burstable B1ms). On a Free Trial subscription PostgreSQL was either restricted (`eastus`, `eastus2`, `westus2`, `southcentralus`) or returned `CapacityNotAvailable` (`centralus`, `northcentralus`, `westus3`). Azure SQL's free offer was available immediately and is free beyond the trial period, so the Azure profile now targets SQL Server. Local development and tests still use H2.

Azure SQL is also restricted in `eastus` for Free Trial subscriptions, so the database is placed with `databaseLocation` (the current sandbox uses `centralus`) while everything else stays in the resource group's region. Check availability with:

```bash
az sql db list-editions -l <region> --query "[?name=='GeneralPurpose'].{status:status,reason:reason}" -o table
```

## Step-by-step setup

All commands assume Bash (Git Bash works on Windows) with the Azure CLI and GitHub CLI signed in (`az login`, `gh auth login`). `sqlcmd` is needed for step 6.

### 1. Register the resource providers (once per subscription)

```bash
for p in Microsoft.App Microsoft.ContainerRegistry Microsoft.Sql Microsoft.OperationalInsights Microsoft.ManagedIdentity; do
  az provider register -n "$p" --wait
done
```

### 2. Create the resource group

```bash
az group create --name psi-sandbox-rg --location eastus
```

### 3. Generate the database passwords and keep them outside the repo

```bash
mkdir -p ~/.psi-sandbox
{
  echo "AZURE_SQL_ADMIN_PASSWORD=Pa$(openssl rand -hex 16)"
  echo "AZURE_SQL_APP_PASSWORD=Ap$(openssl rand -hex 16)"
} > ~/.psi-sandbox/secrets.env
chmod 600 ~/.psi-sandbox/secrets.env
```

### 4. Deploy the shared resources

```bash
set -a; . ~/.psi-sandbox/secrets.env; set +a
az deployment group create \
  --name psi-sandbox-shared \
  --resource-group psi-sandbox-rg \
  --template-file infra/main.bicep \
  --parameters sqlAdminPassword="$AZURE_SQL_ADMIN_PASSWORD" databaseLocation=centralus
```

The deployment workflow reads resource names from the outputs of the named `psi-sandbox-shared` deployment instead of selecting an arbitrary first resource in the group.

### 5. Create the GitHub OIDC identity

The tenant does not let ordinary users register Entra applications, so GitHub Actions signs in with a **user-assigned managed identity** that has federated credentials. It needs `Contributor` on the resource group and `AcrPush` on the registry — the registry has no admin account to fall back on.

```bash
export MSYS_NO_PATHCONV=1   # Git Bash only: stops /subscriptions/... being rewritten as a Windows path
RG=psi-sandbox-rg
# This repository's OIDC tokens use GitHub's immutable-ID subject format
# (owner@ownerId/repo@repoId). The deploy log prints the exact subject if login fails.
SUBJECT=repo:corbetteweb@9367117/PSI-sandbox@1379956902
az identity create -g $RG -n psisandbox-github
az identity federated-credential create -g $RG --identity-name psisandbox-github \
  -n github-env-azure-sandbox --issuer https://token.actions.githubusercontent.com \
  --subject "$SUBJECT:environment:azure-sandbox" --audiences api://AzureADTokenExchange
az identity federated-credential create -g $RG --identity-name psisandbox-github \
  -n github-ref-main --issuer https://token.actions.githubusercontent.com \
  --subject "$SUBJECT:ref:refs/heads/main" --audiences api://AzureADTokenExchange

PRINCIPAL=$(az identity show -g $RG -n psisandbox-github --query principalId -o tsv)
ACR_ID=$(az acr show -g $RG -n "$(az deployment group show -g $RG -n psi-sandbox-shared --query properties.outputs.registryName.value -o tsv)" --query id -o tsv)
az role assignment create --assignee-object-id "$PRINCIPAL" --assignee-principal-type ServicePrincipal \
  --role Contributor --scope "$(az group show -n $RG --query id -o tsv)"
az role assignment create --assignee-object-id "$PRINCIPAL" --assignee-principal-type ServicePrincipal \
  --role AcrPush --scope "$ACR_ID"
```

The two federated credentials cover the deploy job, which runs in the `azure-sandbox` environment, and the branch-cleanup job, which runs on the default branch with no environment.

### 6. Create the application database user

The application does not connect as the server administrator. Create the least-privilege `psi_app` contained user once. Your machine needs a temporary firewall rule while this runs:

```bash
RG=psi-sandbox-rg
SERVER=$(az deployment group show -g $RG -n psi-sandbox-shared --query properties.outputs.sqlServerHost.value -o tsv)
MYIP=$(curl -s https://api.ipify.org)
az sql server firewall-rule create -g $RG -s "${SERVER%%.*}" -n bootstrap-client \
  --start-ip-address "$MYIP" --end-ip-address "$MYIP"

SQLCMDPASSWORD="$AZURE_SQL_ADMIN_PASSWORD" sqlcmd \
  -S "tcp:$SERVER,1433" -d psisandbox -U psiadmin -N -l 60 \
  -v app_password="$AZURE_SQL_APP_PASSWORD" \
  -i infra/bootstrap-app-user.sql

az sql server firewall-rule delete -g $RG -s "${SERVER%%.*}" -n bootstrap-client
```

If the database is paused, the first attempt can fail with error 40613; wait a minute and rerun.

`psi_app` is a member of `db_datareader`, `db_datawriter` and `db_ddladmin` — enough for Flyway to apply migrations and for the application to read and write its own tables, but not to manage the server, logins or other databases. The administrator password is needed only for this step and is never given to the running application.

### 7. Configure GitHub

```bash
. ~/.psi-sandbox/secrets.env
gh api -X PUT repos/corbetteweb/PSI-sandbox/environments/azure-sandbox --silent
gh secret set AZURE_CLIENT_ID --body "$(az identity show -g psi-sandbox-rg -n psisandbox-github --query clientId -o tsv)"
gh secret set AZURE_TENANT_ID --body "$(az account show --query tenantId -o tsv)"
gh secret set AZURE_SUBSCRIPTION_ID --body "$(az account show --query id -o tsv)"
printf '%s' "$AZURE_SQL_APP_PASSWORD" | gh secret set AZURE_SQL_APP_PASSWORD
gh variable set AZURE_RESOURCE_GROUP --body psi-sandbox-rg
```

Repository secrets:

- `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID` — the managed identity from step 5;
- `AZURE_SQL_APP_PASSWORD` — the `psi_app` password, matching the value passed to `bootstrap-app-user.sql`. The administrator password is **not** a repository secret.

Optional repository variables:

- `AZURE_RESOURCE_GROUP` — defaults to `psisandbox-rg` (the current sandbox sets it to `psi-sandbox-rg`)
- `AZURE_DEPLOYMENT_NAME` — defaults to `psi-sandbox-shared`

### 8. Deploy

Push any branch. When CI passes, `Deploy Azure` builds the image, pushes it to the registry and creates or updates that branch's Container App; the URL is in the run summary. `main` deploys to the app named `psi-main`. The automatic trigger always runs `main`'s copy of the deploy workflow, so a branch that changes the workflow itself must be deployed with a manual dispatch on that branch until it is merged. To deploy without a new commit:

```bash
gh workflow run "Deploy Azure" --ref main
```

## Deployment sequencing

Normal Azure deployment is triggered only after the `CI` workflow completes successfully for a branch push. A failing build/test run therefore cannot ship. Manual workflow dispatch remains available for an explicitly selected ref.

Until Azure credentials are configured, the deployment workflow reports that deployment is not configured and exits successfully; this preserves CI while making it explicit that no remote deployment occurred.

## Sandbox security boundaries

The first remote deployment deliberately optimizes for proving the PSPC-4 vertical slice, not for a production network model.

Now addressed:

- the registry has no admin account (`adminUserEnabled: false`); Container Apps pull with a user-assigned managed identity holding `AcrPull`, so no registry password exists for the workflow to handle;
- GitHub Actions authenticates with OIDC federated credentials, so no Azure client secret exists;
- the application connects as the least-privilege `psi_app` user rather than the server administrator.

Still outstanding before reusing this pattern for production:

- Azure SQL remains publicly reachable with the `0.0.0.0` "allow Azure services" firewall rule, which spans every Azure tenant rather than only this subscription. Private networking (VNet integration plus a private endpoint) is the real fix; Entra-only authentication with the app's managed identity would also remove the database password.
- `/actuator/health` is reachable without authentication, though the Azure profile restricts it to a status with no details.

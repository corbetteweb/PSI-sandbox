targetScope = 'resourceGroup'

@description('Short lowercase prefix used for sandbox resources.')
param resourcePrefix string = 'psisandbox'

@description('Azure region for the sandbox.')
param location string = resourceGroup().location

@description('Azure region for the SQL database. Free Trial subscriptions are restricted from provisioning Azure SQL in some regions (including eastus), so it can differ from the rest of the sandbox.')
param databaseLocation string = location

@description('Azure SQL administrator login.')
param sqlAdminLogin string = 'psiadmin'

@secure()
@description('Azure SQL administrator password, used only for one-time provisioning of the psi_app user. The application itself connects as psi_app.')
param sqlAdminPassword string

var acrName = take(toLower(replace('${resourcePrefix}${uniqueString(resourceGroup().id)}', '-', '')), 50)
var sqlServerName = take(toLower('${resourcePrefix}-${uniqueString(resourceGroup().id)}'), 63)
var databaseName = 'psisandbox'

// Built-in AcrPull role. Container Apps pull images with this identity, so the
// registry needs no admin account and no password reaches the workflow.
var acrPullRoleDefinitionId = subscriptionResourceId('Microsoft.Authorization/roleDefinitions', '7f951dda-4ed3-4680-a7ca-43fe172d538d')

resource logs 'Microsoft.OperationalInsights/workspaces@2023-09-01' = {
  name: '${resourcePrefix}-logs'
  location: location
  properties: {
    retentionInDays: 30
    features: {
      enableLogAccessUsingOnlyResourcePermissions: true
    }
  }
  sku: {
    name: 'PerGB2018'
  }
}

resource containerEnvironment 'Microsoft.App/managedEnvironments@2024-03-01' = {
  name: '${resourcePrefix}-env'
  location: location
  properties: {
    appLogsConfiguration: {
      destination: 'log-analytics'
      logAnalyticsConfiguration: {
        customerId: logs.properties.customerId
        sharedKey: listKeys(logs.id, logs.apiVersion).primarySharedKey
      }
    }
  }
}

resource registry 'Microsoft.ContainerRegistry/registries@2023-07-01' = {
  name: acrName
  location: location
  sku: {
    name: 'Standard'
  }
  properties: {
    adminUserEnabled: false
  }
}

resource pullIdentity 'Microsoft.ManagedIdentity/userAssignedIdentities@2023-01-31' = {
  name: '${resourcePrefix}-acr-pull'
  location: location
}

resource acrPullAssignment 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(registry.id, pullIdentity.id, 'AcrPull')
  scope: registry
  properties: {
    roleDefinitionId: acrPullRoleDefinitionId
    principalId: pullIdentity.properties.principalId
    principalType: 'ServicePrincipal'
  }
}

resource sqlServer 'Microsoft.Sql/servers@2023-08-01-preview' = {
  name: sqlServerName
  location: databaseLocation
  properties: {
    administratorLogin: sqlAdminLogin
    administratorLoginPassword: sqlAdminPassword
    minimalTlsVersion: '1.2'
    publicNetworkAccess: 'Enabled'
  }
}

resource allowAzure 'Microsoft.Sql/servers/firewallRules@2023-08-01-preview' = {
  parent: sqlServer
  name: 'AllowAllWindowsAzureIps'
  properties: {
    startIpAddress: '0.0.0.0'
    endIpAddress: '0.0.0.0'
  }
}

// Azure SQL Database free offer: serverless General Purpose with the monthly
// free limit applied. When the free allowance runs out the database pauses
// until the next month instead of billing.
resource database 'Microsoft.Sql/servers/databases@2023-08-01-preview' = {
  parent: sqlServer
  name: databaseName
  location: databaseLocation
  sku: {
    name: 'GP_S_Gen5'
    tier: 'GeneralPurpose'
    family: 'Gen5'
    capacity: 2
  }
  properties: {
    useFreeLimit: true
    freeLimitExhaustionBehavior: 'AutoPause'
    autoPauseDelay: 60
    minCapacity: json('0.5')
    maxSizeBytes: 34359738368
    requestedBackupStorageRedundancy: 'Local'
  }
}

output containerAppsEnvironmentName string = containerEnvironment.name
output registryName string = registry.name
output registryLoginServer string = registry.properties.loginServer
output registryPullIdentityId string = pullIdentity.id
output sqlServerHost string = sqlServer.properties.fullyQualifiedDomainName
output sqlDatabase string = database.name
output sqlAdminLogin string = sqlAdminLogin

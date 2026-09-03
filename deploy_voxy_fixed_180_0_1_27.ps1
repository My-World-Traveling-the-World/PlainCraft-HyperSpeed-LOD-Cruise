param()

$ErrorActionPreference = 'Stop'

& (Join-Path $PSScriptRoot 'deploy_voxy_dynamic_80_180_0_1_26.ps1') `
    -Version '0.1.27-local' `
    -ConfigVersion 20 `
    -DeploymentTag 'voxy-fixed-180' `
    -NormalSubdivision 80.0 `
    -CruiseSubdivision 180.0 `
    -CruiseMinimum 180.0 `
    -CruiseMaximum 180.0 `
    -DynamicVoxySubdivision $false `
    -WaterSeamGuard $false `
    -WaterSubdivisionMaximum 180.0

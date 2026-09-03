param()

$ErrorActionPreference = 'Stop'

& (Join-Path $PSScriptRoot 'deploy_voxy_dynamic_80_180_0_1_26.ps1') `
    -Version '0.1.29-local' `
    -ConfigVersion 21 `
    -DeploymentTag 'voxy-single-lod-2' `
    -NormalSubdivision 80.0 `
    -CruiseSubdivision 180.0 `
    -CruiseMinimum 180.0 `
    -CruiseMaximum 180.0 `
    -DynamicVoxySubdivision $false `
    -WaterSeamGuard $false `
    -WaterSubdivisionMaximum 180.0 `
    -SingleVoxyLodLock $true `
    -LockedVoxyLodLevel 2 `
    -SelfTestCount 12 `
    -ModifiedFiles @(
        'CruiseVoxySingleLodPolicy.java',
        'VoxyTraversalShaderCruiseMixin.java',
        'VoxyTraversalUniformCruiseMixin.java',
        'CruiseVoxySingleLodPolicySelfTest.java',
        'CruiseConfig.java',
        'CruiseState.java',
        'CruiseController.java',
        'plaincraft-hyperspeed-lod-cruise.mixins.json',
        'build.gradle',
        'gradle.properties',
        'config-example.json',
        'fabric.mod.json',
        'README.md',
        'deploy_voxy_dynamic_80_180_0_1_26.ps1',
        'deploy_voxy_single_lod_2_0_1_29.ps1'
    )

param()

$ErrorActionPreference = 'Stop'

$version = '0.1.25-local'
$project = $PSScriptRoot
$source = Join-Path $project "build\libs\plaincraft-hyperspeed-lod-cruise-$version.jar"
$root = 'D:\minecraft\修补mod'
$instance = 'D:\minecraft\Plain Craft Launcher 2\.minecraft\versions\【云游四海】WAYFARING'
$targetName = "[极速飞行]plaincraft-hyperspeed-lod-cruise-$version.jar"
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backupLabel = "hyperspeed-voxy-water-seam-$stamp"
$rollback = Join-Path $root "回滚备份\$backupLabel"
$history = Join-Path $root "1.6-RC1 构建产物\历史备份\$backupLabel"
$recordPath = Join-Path $root "1.6.05后续更新\deployment-hyperspeed-voxy-water-seam-0.1.25-$stamp.json"
$configPath = Join-Path $instance 'config\plaincraft-hyperspeed-lod-cruise.json'

$targets = @(
    [pscustomobject]@{ Label = '正式实例'; Directory = (Join-Path $instance 'mods') },
    [pscustomobject]@{ Label = '含前置发布'; Directory = (Join-Path $root '包含所有前置-CAIMEO自己写的mod\极速飞行LOD巡航') },
    [pscustomobject]@{ Label = '不含前置发布'; Directory = (Join-Path $root '不包含前置-CAIMEO自己写的mod\极速飞行LOD巡航') },
    [pscustomobject]@{ Label = '实时更新线'; Directory = (Join-Path $root '1.6.05后续更新\极速飞行LOD巡航') },
    [pscustomobject]@{ Label = '构建产物'; Directory = (Join-Path $root '1.6-RC1 构建产物\极速飞行LOD巡航') }
)

if (-not (Test-Path -LiteralPath $source -PathType Leaf)) {
    throw "Missing build artifact: $source"
}

$expectedDirectories = @(
    (Join-Path $instance 'mods'),
    (Join-Path $root '包含所有前置-CAIMEO自己写的mod\极速飞行LOD巡航'),
    (Join-Path $root '不包含前置-CAIMEO自己写的mod\极速飞行LOD巡航'),
    (Join-Path $root '1.6.05后续更新\极速飞行LOD巡航'),
    (Join-Path $root '1.6-RC1 构建产物\极速飞行LOD巡航')
) | ForEach-Object { [IO.Path]::GetFullPath($_).TrimEnd('\') }

foreach ($target in $targets) {
    $resolved = [IO.Path]::GetFullPath($target.Directory).TrimEnd('\')
    if ($resolved -notin $expectedDirectories) {
        throw "Refusing to modify unexpected directory: $resolved"
    }
    if (-not (Test-Path -LiteralPath $resolved -PathType Container)) {
        throw "Missing deployment directory: $resolved"
    }
}

New-Item -ItemType Directory -Path $rollback -Force | Out-Null
New-Item -ItemType Directory -Path $history -Force | Out-Null

function Get-Sha256([string]$path) {
    return (Get-FileHash -Algorithm SHA256 -LiteralPath $path).Hash.ToUpperInvariant()
}

$backups = @()
for ($index = 0; $index -lt $targets.Count; ++$index) {
    $target = $targets[$index]
    $existing = @(Get-ChildItem -LiteralPath $target.Directory -File |
        Where-Object { $_.Name -match '^\[极速飞行\]plaincraft-hyperspeed-lod-cruise-.*\.jar$' })
    foreach ($jar in $existing) {
        $backupName = '{0:D2}-{1}-{2}' -f ($index + 1), $target.Label, $jar.Name
        $rollbackPath = Join-Path $rollback $backupName
        $historyPath = Join-Path $history $backupName
        Copy-Item -LiteralPath $jar.FullName -Destination $rollbackPath -Force
        Copy-Item -LiteralPath $jar.FullName -Destination $historyPath -Force
        $backups += [pscustomobject]@{
            label = $target.Label
            original = $jar.FullName
            sha256 = Get-Sha256 $jar.FullName
            rollback = $rollbackPath
            history = $historyPath
        }
    }
}

$configBackup = $null
if (Test-Path -LiteralPath $configPath -PathType Leaf) {
    $rollbackConfig = Join-Path $rollback 'plaincraft-hyperspeed-lod-cruise.json'
    $historyConfig = Join-Path $history 'plaincraft-hyperspeed-lod-cruise.json'
    Copy-Item -LiteralPath $configPath -Destination $rollbackConfig -Force
    Copy-Item -LiteralPath $configPath -Destination $historyConfig -Force
    $configBackup = [pscustomobject]@{
        original = $configPath
        sha256 = Get-Sha256 $configPath
        rollback = $rollbackConfig
        history = $historyConfig
        migration = 'First launch upgrades config v17 to v18 and adds the water seam guard defaults.'
    }
}

$sourceHash = Get-Sha256 $source
$deployments = @()
foreach ($target in $targets) {
    $existing = @(Get-ChildItem -LiteralPath $target.Directory -File |
        Where-Object { $_.Name -match '^\[极速飞行\]plaincraft-hyperspeed-lod-cruise-.*\.jar$' })
    foreach ($jar in $existing) {
        Remove-Item -LiteralPath $jar.FullName -Force
    }
    $destination = Join-Path $target.Directory $targetName
    Copy-Item -LiteralPath $source -Destination $destination -Force
    $deployedHash = Get-Sha256 $destination
    if ($deployedHash -ne $sourceHash) {
        throw "Hash mismatch after deployment: $destination"
    }
    $deployments += [pscustomobject]@{
        label = $target.Label
        path = $destination
        sha256 = $deployedHash
        length = (Get-Item -LiteralPath $destination).Length
    }
}

$updateRelease = Join-Path $root '1.6.05后续更新\极速飞行LOD巡航'
Copy-Item -LiteralPath (Join-Path $project 'README.md') -Destination (Join-Path $updateRelease '使用说明.md') -Force
Copy-Item -LiteralPath (Join-Path $project 'config-example.json') -Destination (Join-Path $updateRelease '配置示例.json') -Force

$record = [ordered]@{
    deployedAt = (Get-Date).ToString('o')
    version = $version
    source = [ordered]@{
        path = $source
        sha256 = $sourceHash
        length = (Get-Item -LiteralPath $source).Length
    }
    behavior = [ordered]@{
        diagnosis = 'Voxy parent/child LOD hard transition is amplified by iterationRP water depth and refraction.'
        waterDetection = 'Nine client heightmap samples every 5 ticks; ocean/river biome or at least 5 water columns.'
        waterSubdivisionMaximum = 64
        exitHysteresis = '8 samples (about 2 seconds)'
        chunkLoads = 'None'
        normalWorldSubdivision = 64
        cruiseDynamicRangeAwayFromWater = '64-128'
        rendererReload = 'None'
        unchanged = 'Client render/simulation distance, ServerChunkCache tiers, Sodium, VSS, light freeze, giant trees.'
    }
    validations = [ordered]@{
        offlineBuild = 'passed with JDK 21 and Gradle 9.4.1'
        selfTests = '11 passed'
        productionJarTestClasses = 0
        waterGuardImmediateCap = '96 -> 64 in one tick'
        runtimeQueries = 'Client hasChunk + WORLD_SURFACE heightmap + FluidState only'
        deployedHashesVerified = $true
        cruiseConfigVersion = 18
    }
    modifiedFiles = @(
        'CruiseWaterSeamPolicy.java',
        'CruiseWaterSeamGuard.java',
        'CruiseVoxySubdivisionController.java',
        'CruiseConfig.java',
        'CruiseController.java',
        'HyperSpeedCruiseClient.java',
        'CruiseVoxySubdivisionPolicySelfTest.java',
        'CruiseWaterSeamPolicySelfTest.java',
        'build.gradle',
        'gradle.properties',
        'config-example.json',
        'README.md',
        'deploy.py'
    )
    configBackup = $configBackup
    backups = $backups
    deployments = $deployments
}

$record | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $recordPath -Encoding UTF8
Write-Output $recordPath
Write-Output $sourceHash


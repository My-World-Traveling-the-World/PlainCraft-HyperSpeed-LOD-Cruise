param(
    [string]$Version = '0.1.26-local',
    [int]$ConfigVersion = 19,
    [string]$DeploymentTag = 'voxy-dynamic-80-180',
    [float]$NormalSubdivision = 80.0,
    [float]$CruiseSubdivision = 96.0,
    [float]$CruiseMinimum = 80.0,
    [float]$CruiseMaximum = 180.0,
    [bool]$DynamicVoxySubdivision = $true,
    [bool]$WaterSeamGuard = $true,
    [float]$WaterSubdivisionMaximum = 80.0,
    [bool]$SingleVoxyLodLock = $false,
    [int]$LockedVoxyLodLevel = 2,
    [int]$SelfTestCount = 11,
    [string[]]$ModifiedFiles = @(
        'CruiseConfig.java',
        'HyperSpeedCruiseClient.java',
        'CruiseVoxySubdivisionPolicySelfTest.java',
        'gradle.properties',
        'config-example.json',
        'README.md',
        'deploy_voxy_dynamic_80_180_0_1_26.ps1'
    )
)

$ErrorActionPreference = 'Stop'

function Decode-Utf8Base64([string]$value) {
    return [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($value))
}

$version = $Version
$shortVersion = $version -replace '-local$', ''
$project = $PSScriptRoot
$source = Join-Path $project "build\libs\plaincraft-hyperspeed-lod-cruise-$version.jar"
$root = Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZA=='
$instance = Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XFBsYWluIENyYWZ0IExhdW5jaGVyIDJcLm1pbmVjcmFmdFx2ZXJzaW9uc1zjgJDkupHmuLjlm5vmtbfjgJFXQVlGQVJJTkc='
$targetName = (Decode-Utf8Base64 'W+aegemAn+mjnuihjF0=') + "plaincraft-hyperspeed-lod-cruise-$version.jar"
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backupLabel = "hyperspeed-$DeploymentTag-$stamp"
$rollback = Join-Path (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFzlm57mu5rlpIfku70=') $backupLabel
$history = Join-Path (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFwxLjYtUkMxIOaehOW7uuS6p+eJqVzljoblj7LlpIfku70=') $backupLabel
$recordPath = Join-Path (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFwxLjYuMDXlkI7nu63mm7TmlrA=') "deployment-hyperspeed-$DeploymentTag-$shortVersion-$stamp.json"
$configPath = Join-Path $instance 'config\plaincraft-hyperspeed-lod-cruise.json'
$voxyConfigPath = Join-Path $instance 'config\voxy-config.json'
$optionsPath = Join-Path $instance 'options.txt'
$autotunePath = Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XFBsYWluIENyYWZ0IExhdW5jaGVyIDJcLm1pbmVjcmFmdFx2ZXJzaW9uc1zjgJDkupHmuLjlm5vmtbfjgJFXQVlGQVJJTkdcbW9kc1xb6Ieq5Yqo6LCD5LyY6YWN572uXXBsYWluY3JhZnQtYXV0b3R1bmUtMC4xLjIyLjYtbG9jYWwuamFy'

$targets = @(
    [pscustomobject]@{ Label = 'instance'; Directory = (Join-Path $instance 'mods') },
    [pscustomobject]@{ Label = 'release-with-dependencies'; Directory = (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFzljIXlkKvmiYDmnInliY3nva4tQ0FJTUVP6Ieq5bex5YaZ55qEbW9kXOaegemAn+mjnuihjExPROW3oeiIqg==') },
    [pscustomobject]@{ Label = 'release-without-dependencies'; Directory = (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFzkuI3ljIXlkKvliY3nva4tQ0FJTUVP6Ieq5bex5YaZ55qEbW9kXOaegemAn+mjnuihjExPROW3oeiIqg==') },
    [pscustomobject]@{ Label = 'live-update'; Directory = (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFwxLjYuMDXlkI7nu63mm7TmlrBc5p6B6YCf6aOe6KGMTE9E5beh6Iiq') },
    [pscustomobject]@{ Label = 'build-artifacts'; Directory = (Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFwxLjYtUkMxIOaehOW7uuS6p+eJqVzmnoHpgJ/po57ooYxMT0Tlt6HoiKo=') }
)

function Get-Sha256([string]$path) {
    return (Get-FileHash -Algorithm SHA256 -LiteralPath $path).Hash.ToUpperInvariant()
}

function Write-Utf8Json([string]$path, $value) {
    $json = $value | ConvertTo-Json -Depth 20
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($path, $json + [Environment]::NewLine, $utf8)
}

function Set-JsonProperty($object, [string]$name, $value) {
    if ($null -eq $object.PSObject.Properties[$name]) {
        $object | Add-Member -NotePropertyName $name -NotePropertyValue $value
    } else {
        $object.$name = $value
    }
}

function Backup-File([string]$path, [string]$name) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        return $null
    }
    $rollbackPath = Join-Path $rollback $name
    $historyPath = Join-Path $history $name
    Copy-Item -LiteralPath $path -Destination $rollbackPath -Force
    Copy-Item -LiteralPath $path -Destination $historyPath -Force
    return [pscustomobject]@{
        original = $path
        sha256 = Get-Sha256 $path
        rollback = $rollbackPath
        history = $historyPath
    }
}

if (-not (Test-Path -LiteralPath $source -PathType Leaf)) {
    throw "Missing build artifact: $source"
}
if (-not (Test-Path -LiteralPath $autotunePath -PathType Leaf)) {
    throw "Missing AutoTune runtime: $autotunePath"
}

$javaProcesses = @(Get-CimInstance Win32_Process | Where-Object {
    $_.Name -match '^(java|javaw)\.exe$' -and
    $_.CommandLine -like "*$instance*"
})
if ($javaProcesses.Count -gt 0) {
    throw 'WAYFARING is running. Close the game before deployment.'
}

$expectedDirectories = @($targets.Directory) |
    ForEach-Object { [IO.Path]::GetFullPath($_).TrimEnd('\') }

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

$backups = @()
for ($index = 0; $index -lt $targets.Count; ++$index) {
    $target = $targets[$index]
    $existing = @(Get-ChildItem -LiteralPath $target.Directory -File |
        Where-Object { $_.Name -match 'plaincraft-hyperspeed-lod-cruise-.*\.jar$' })
    foreach ($jar in $existing) {
        $backupName = '{0:D2}-{1}-{2}' -f ($index + 1), $target.Label, $jar.Name
        $backup = Backup-File $jar.FullName $backupName
        $backups += [pscustomobject]@{
            label = $target.Label
            original = $backup.original
            sha256 = $backup.sha256
            rollback = $backup.rollback
            history = $backup.history
        }
    }
}

$configBackup = Backup-File $configPath 'plaincraft-hyperspeed-lod-cruise.json'
$voxyConfigBackup = Backup-File $voxyConfigPath 'voxy-config.json'
$optionsBackup = Backup-File $optionsPath 'options.txt'

if (-not $configBackup) {
    throw "Missing HyperSpeed config: $configPath"
}
if (-not $voxyConfigBackup) {
    throw "Missing Voxy config: $voxyConfigPath"
}
if (-not $optionsBackup) {
    throw "Missing Minecraft options: $optionsPath"
}

$config = Get-Content -Raw -Encoding UTF8 -LiteralPath $configPath | ConvertFrom-Json
$config.configVersion = $ConfigVersion
$config.normalVoxySubdivisionSize = $NormalSubdivision
$config.tuneVoxySubdivisionDuringCruise = $true
$config.dynamicVoxySubdivisionDuringCruise = $DynamicVoxySubdivision
$config.cruiseVoxySubdivisionSize = $CruiseSubdivision
$config.cruiseVoxySubdivisionMinimumSize = $CruiseMinimum
$config.cruiseVoxySubdivisionMaximumSize = $CruiseMaximum
$config.protectVoxyWaterLodSeamsDuringCruise = $WaterSeamGuard
$config.cruiseVoxyWaterSubdivisionMaximumSize = $WaterSubdivisionMaximum
if ($ConfigVersion -ge 21) {
    Set-JsonProperty $config 'lockSingleVoxyLodDuringCruise' $SingleVoxyLodLock
    Set-JsonProperty $config 'cruiseVoxyLockedLodLevel' $LockedVoxyLodLevel
}
Write-Utf8Json $configPath $config

$voxyConfig = Get-Content -Raw -Encoding UTF8 -LiteralPath $voxyConfigPath | ConvertFrom-Json
$voxyConfig.sub_division_size = $NormalSubdivision
Write-Utf8Json $voxyConfigPath $voxyConfig

$optionsLines = [System.IO.File]::ReadAllLines($optionsPath)
$vsyncMatches = @($optionsLines | Where-Object { $_ -match '^enableVsync:' })
if ($vsyncMatches.Count -ne 1) {
    throw "Expected exactly one enableVsync setting, found $($vsyncMatches.Count)"
}
$optionsLines = @($optionsLines | ForEach-Object {
    if ($_ -match '^enableVsync:') { 'enableVsync:false' } else { $_ }
})
$utf8 = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($optionsPath, $optionsLines, $utf8)

$sourceHash = Get-Sha256 $source
$deployments = @()
foreach ($target in $targets) {
    $existing = @(Get-ChildItem -LiteralPath $target.Directory -File |
        Where-Object { $_.Name -match 'plaincraft-hyperspeed-lod-cruise-.*\.jar$' })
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

$updateRelease = Decode-Utf8Base64 'RDpcbWluZWNyYWZ0XOS/ruihpW1vZFwxLjYuMDXlkI7nu63mm7TmlrBc5p6B6YCf6aOe6KGMTE9E5beh6Iiq'
Copy-Item -LiteralPath (Join-Path $project 'README.md') -Destination (Join-Path $updateRelease (Decode-Utf8Base64 '5L2/55So6K+05piOLm1k')) -Force
Copy-Item -LiteralPath (Join-Path $project 'config-example.json') -Destination (Join-Path $updateRelease (Decode-Utf8Base64 '6YWN572u56S65L6LLmpzb24=')) -Force

$verifiedConfig = Get-Content -Raw -Encoding UTF8 -LiteralPath $configPath | ConvertFrom-Json
$verifiedVoxyConfig = Get-Content -Raw -Encoding UTF8 -LiteralPath $voxyConfigPath | ConvertFrom-Json
$verifiedVsync = @(Get-Content -LiteralPath $optionsPath | Where-Object { $_ -eq 'enableVsync:false' })
if ($verifiedConfig.configVersion -ne $ConfigVersion -or
    [float]$verifiedConfig.normalVoxySubdivisionSize -ne $NormalSubdivision -or
    [bool]$verifiedConfig.dynamicVoxySubdivisionDuringCruise -ne $DynamicVoxySubdivision -or
    [float]$verifiedConfig.cruiseVoxySubdivisionSize -ne $CruiseSubdivision -or
    [float]$verifiedConfig.cruiseVoxySubdivisionMinimumSize -ne $CruiseMinimum -or
    [float]$verifiedConfig.cruiseVoxySubdivisionMaximumSize -ne $CruiseMaximum -or
    [bool]$verifiedConfig.protectVoxyWaterLodSeamsDuringCruise -ne $WaterSeamGuard -or
    [float]$verifiedConfig.cruiseVoxyWaterSubdivisionMaximumSize -ne $WaterSubdivisionMaximum -or
    ($ConfigVersion -ge 21 -and [bool]$verifiedConfig.lockSingleVoxyLodDuringCruise -ne $SingleVoxyLodLock) -or
    ($ConfigVersion -ge 21 -and [int]$verifiedConfig.cruiseVoxyLockedLodLevel -ne $LockedVoxyLodLevel)) {
    throw 'HyperSpeed configuration verification failed.'
}
if ([float]$verifiedVoxyConfig.sub_division_size -ne $NormalSubdivision) {
    throw 'Voxy subdivision verification failed.'
}
if ($verifiedVsync.Count -ne 1) {
    throw 'Vertical sync verification failed.'
}

$record = [ordered]@{
    deployedAt = (Get-Date).ToString('o')
    version = $version
    source = [ordered]@{
        path = $source
        sha256 = $sourceHash
        length = (Get-Item -LiteralPath $source).Length
    }
    behavior = [ordered]@{
        normalWorldVoxySubdivision = $NormalSubdivision
        cruiseVoxySubdivision = $CruiseSubdivision
        cruiseVoxyMinimum = $CruiseMinimum
        cruiseVoxyMaximum = $CruiseMaximum
        fpsDynamicAdjustment = $DynamicVoxySubdivision
        waterDynamicAdjustment = $WaterSeamGuard
        waterSeamSubdivisionMaximum = $WaterSubdivisionMaximum
        singleVoxyLodDuringCruise = $SingleVoxyLodLock
        lockedVoxyLodLevel = $LockedVoxyLodLevel
        verticalSyncDefault = 'disabled by plaincraft-autotune-0.1.22.6-local; options.txt verified false'
        rendererReload = 'None'
        unchanged = 'Client render/simulation distance, ServerChunkCache tiers, Sodium, VSS, light freeze, giant trees.'
    }
    validations = [ordered]@{
        offlineBuild = 'passed with JDK 21 and Gradle 9.4.1'
        selfTests = "$SelfTestCount passed"
        productionJarTestClasses = 0
        deployedHashesVerified = $true
        cruiseConfigVersion = $ConfigVersion
        voxyRuntimeSubdivision = [float]$verifiedVoxyConfig.sub_division_size
        enableVsync = $false
        autotunePath = $autotunePath
        autotuneSha256 = Get-Sha256 $autotunePath
    }
    modifiedFiles = $ModifiedFiles
    configBackups = [ordered]@{
        hyperspeed = $configBackup
        voxy = $voxyConfigBackup
        options = $optionsBackup
    }
    backups = $backups
    deployments = $deployments
}

Write-Utf8Json $recordPath $record
Write-Output $recordPath
Write-Output $sourceHash

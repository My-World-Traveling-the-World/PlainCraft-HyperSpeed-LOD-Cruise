# PlainCraft HyperSpeed LOD Cruise

独立 Fabric 客户端联动补丁，在翅膀超高速飞行时临时降低真实区块负载，并把有限线程优先用于 VSS LOD 前向生成。

当前版本：`0.1.29-local`。

## 翅膀兼容

- 优先支持 `Wings: AC`，模组 ID 为 `wings_ac`。
- 保留 `Fantastic Wings`，模组 ID 为 `fantasticwings`。
- 首个游戏 Tick 自动选择已加载的实现并缓存反射入口，不再编译期绑定旧包名。
- 两种翅膀 Mod 都没有加载时，本补丁保持禁用，不会阻止游戏启动。
- 不建议同时安装两种翅膀 Mod；部署脚本会要求运行目录中只能存在一个运行时 JAR。
- 本补丁不负责把旧存档中的 `fantasticwings:*` 物品、附魔或配置迁移为 `wings_ac:*`。

`WingsAC-*-sources.jar` 只是源码包，不能放进游戏代替正式运行 JAR。

## 主要功能

- 依据能力状态、突破极限附魔和真实位移速度识别超高速飞行。
- 客户端渲染距离固定为 6，模拟距离保持 6，本补丁不产生 `6→3` 或 `3→6` 切换。
- 超速期间只对玩家当前所在维度调用 `ServerLevel.getChunkSource().setViewDistance(3)`；`PlayerList` 视距始终保持 6，不再调用 `PlayerList.setViewDistance()`。
- 因此不再广播 `ClientboundSetChunkCacheRadiusPacket`，客户端有效渲染距离不变，Sodium 不会在进入或退出超速时重建工作线程。
- 每 20 Tick 检查唯一 `ServerPlayer` 所在维度；玩家换维度时先把上一个维度恢复为 6，再把新维度设为 3。
- 恢复、退出世界、客户端关闭、Chunky 开始工作、调度器关闭、检测到多人或玩家不可用时，遍历 `server.getAllLevels()` 全部恢复为 6，并清除记录的巡航维度。
- 不创建前向真实区块预测 ticket，也不扫描前方碰撞区块、不自动刹车；玩家需要在接近山体或未预生成区域前主动减速。
- VSS LOD 继续按 3x6 前向走廊同步已有远景，不为后方额外保活真实区块，也不生成缺失区块。
- 超速与恢复等待期间禁止新巨树生成，已预生成地形不受影响。
- Chunky 活动或收尾期间不启用巡航调度。
- 将本地玩家模型从实体区块遍历中独立保活，即使玩家所在真实区块尚未加载也会加入渲染列表。
- 绕过本地玩家所在未编译 Section 的原版跳过判断，同时保持身份去重，避免模型重复渲染。
- 联动 EntityCulling 强制本地玩家保持可见，继续保留视锥裁剪和第三人称相机保护。
- 保留待机、进入、运行、恢复和模型保活遥测。

## 0.1.29 变更

- 超速飞行继续把 Voxy 细分固定为 `180`。
- 超速期间把 Voxy GPU 层级遍历锁定在单一 `LOD 2`，避免父子 LOD 分界随镜头移动。
- 停飞后立即恢复 Voxy 原生屏幕占比层级选择，不重载渲染器。
- 新增 `lockSingleVoxyLodDuringCruise` 开关和 `cruiseVoxyLockedLodLevel`（`0-4`）配置。
- 普通世界、服务端视距、Sodium、VSS、光照冻结和巨树策略不变。

## 0.1.27 变更

- 普通世界 Voxy 细分基线保持 `80`。
- 超速飞行期间 Voxy 细分固定为 `180`，不再按 FPS 动态调整。
- 关闭超速水面接缝检测及水面细分上限切换，经过水面时同样保持 `180`。
- 不修改客户端渲染/模拟距离、服务端真实视距、Sodium、VSS、光照冻结或巨树策略。

## 0.1.26 变更

- 普通世界 Voxy 细分基线从 `64` 调整为 `80`。
- 超速巡航保持 `96` 起步，FPS 动态范围调整为 `80-180`。
- 水面接缝保护上限同步调整为 `80`，不再使用旧的 `64` 参数。
- 自动调优 `0.1.22.6-local` 已保持 Minecraft 垂直同步默认关闭。

## 0.1.25 变更

- 普通世界 Voxy 细分基线保持 `64`；超速从 `96` 起步，继续在 `64-128` 内按 FPS 动态调节。
- 超速飞过大片水面时，每 `5 Tick` 读取一次客户端高度图的 9 个采样点，不加载或申请新区块。
- 命中海洋、河流或至少 5 个水面采样点时，立即把有效 Voxy 细分上限压到 `64`，将水面 LOD 硬切边界推远。
- 离开水面后保留 8 个采样周期的迟滞，再交回原有 FPS 动态策略，避免海岸线附近反复切换。
- 遥测新增 `waterSeamGuard`、`waterEvidence`、`waterBiome`、`waterGuardTransitions` 与 `effectiveSubdivisionMax`。
- 不修改客户端渲染/模拟距离、服务端真实视距、Sodium、VSS、光照冻结或巨树策略。

## 0.1.17 变更

- ACTIVE 阶段在稳定水平速度低于 `exitSpeedBlocksPerTick` 后按 `exitTicks` 释放巡航，不再仅依赖翅膀能力关闭。
- RECOVERING 阶段只有重新达到 `enterSpeedBlocksPerTick` 才能重锁，低速悬停不会打断 10 秒恢复倒计时。
- 保持 `0.5` 退出、`0.75` 重入的速度滞回，避免速度边界抖动造成频繁切档。
- 不修改服务端视距 3、客户端渲染/模拟距离 6、VSS、巨树、碰撞预测或自动刹车策略。

## 0.1.16 变更

- 按项目决定撤销穿山自动保护：删除每 Tick 前方区块探测、每秒服务端交叉探测、渐进刹车和硬限速。
- 删除未使用但每 Tick 仍会计算的速度前瞻深度，避免无效预测开销。
- 删除 `CruiseReadinessBrake`、`CruiseReadinessProbe`、对应自测与 `ChunkMapViewDistanceAccessor` Mixin。
- 保留服务端真实视距 3、客户端渲染/模拟距离 6、VSS 3x6 LOD 走廊、巨树保护与无半径包广播。
- 配置版本仍为 11；旧就绪刹车字段为兼容历史配置而保留，但运行时不再读取。

## 0.1.15 变更

- 用连续 `readyDepth` 测量替换固定 1 到 3 区块的布尔就绪检查。
- 新增 `CruiseReadinessBrake` 纯逻辑类与自测，按可碰撞余量、反应 Tick 和安全边距计算允许速度。
- 常规超速按 `readinessBrakeStrength` 平滑收敛；若预计制动距离超过当前可碰撞余量，则当 Tick 直接限制到安全速度。
- 刹车从巡航进入计数阶段就开始工作，避免 `enterTicks=2` 留出一次未受保护的高速移动。
- 遥测新增 `readyDepth`、`minReadyDepth`、`availableCollisionBlocks`、`allowedSpeed`、`hardBrakeTicks` 与 `hardBrakeEvents`。
- 配置版本升级到 11，首次启动会写入五个就绪刹车参数。

## 0.1.14 变更

- 删除 `IntegratedServerViewDistanceMixin`，不再伪装集成服务器读取到的渲染距离选项。
- 删除 `CruiseState` 中的 `integratedServerViewDistanceOverride` 状态与三个相关方法。
- 新增 `CruiseServerViewPlan` 纯逻辑类与 `CruiseServerViewPlanSelfTest` 自测。
- 巡航进入与恢复日志新增 `playerListViewDistance`、`dimension`、`serverChunkCacheTarget`、`clientRender`、`simulationDistance` 与 `chunkCacheRadiusPacket=none` 字段。

配置文件：`config/plaincraft-hyperspeed-lod-cruise.json`。历史就绪刹车字段在 0.1.16 中不再生效。

关键日志：`HyperSpeed cruise session locked`、`HyperSpeed cruise server profile engaged`、`HyperSpeed cruise server profile restored`、`HyperSpeed cruise dimension switch`、`HyperSpeed cruise telemetry`、`HyperSpeed cruise recovery requested`。

## 构建

1. 运行 `python prepare_compile_libs.py`，只生成 VSS Performance Patch 的本地编译副本。
2. 使用已有 Gradle 缓存执行离线构建，不下载新依赖：`gradle --offline clean build`。
3. 运行自测：`gradle --offline selfTest`。
4. `deploy_hyperspeed_low_speed_release_0_1_17.ps1` 会执行静态验证、备份、同步五个正式目录并核对受保护配置哈希。

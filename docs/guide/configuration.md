# 配置参考

配置文件路径：`config/plaincraft-hyperspeed-lod-cruise.json`（首次启动自动生成，每次加载会执行 `migrate()` 与 `validate()` 并回写格式化 JSON；仓库根目录提供 [config-example.json](../../config-example.json) 作为基线示例）。当前配置版本：`configVersion = 21`。

## 1. 巡航判定与飞行控制

| 字段 | 默认值 | 校验范围 | 说明 |
| --- | --- | --- | --- |
| `enabled` | `true` | `boolean` | 总开关 |
| `requireLimitBreak` | `true` | `boolean` | 是否要求具备突破极限附魔才判定巡航 |
| `enterSpeedBlocksPerTick` | `0.75` | `0.5..128.0` | 进入巡航的水平速度阈值（格/tick） |
| `exitSpeedBlocksPerTick` | `0.5` | `0.25..enterSpeed` | 退出巡航的水平速度阈值（滞回下限） |
| `enterTicks` | `2` | `1..200` | 连续超速多少 tick 进入巡航 |
| `exitTicks` | `10` | `1..400` | 低于退出速度多少 tick 释放巡航 |
| `allowUltraSpeedWithoutLimitBreak` | `true` | `boolean` | 无附魔时达到极高速度是否仍允许触发保护 |
| `ultraSpeedBypassBlocksPerTick` | `4.0` | `enterSpeed..128.0` | 绕过附魔要求的极速阈值 |
| `speedHoldDecayPerTick` | `0.94` | `0.5..0.999` | 速度保持衰减系数 |

## 2. 本地玩家模型与相机保护

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `keepPlayerModelVisibleDuringFastFlight` | `true` | 高速飞行期间保持本地玩家模型可见 |
| `modelKeepaliveSpeedBlocksPerTick` | `1.0` | 模型保活速度阈值（`0.25..128.0`） |
| `forceThirdPersonDuringFastFlight` | `true` | 高速飞行期间保护第三人称视角可见性 |
| `forceLocalPlayerNoCullingDuringFastFlight` | `true` | 绕过玩家模型裁剪 |
| `forceLocalPlayerRenderWithoutChunk` | `true` | 真实区块未就绪时仍允许渲染本地玩家 |
| `forceEntityCullingVisibilityDuringFastFlight` | `true` | 联动 EntityCulling 强制本地玩家可见 |

## 3. 视距、光照与走廊调度

| 字段 | 默认值 | 校验范围 | 说明 |
| --- | --- | --- | --- |
| `tuneClientRenderDistance` | `true` | `boolean` | 是否参与客户端渲染策略 |
| `cruiseRenderDistance` | `3` | `3..8` | 巡航目标渲染参考值 |
| `tuneIntegratedServer` | `true` | `boolean` | 是否按维度调整集成服务端 `ServerChunkCache` 视距 |
| `cruiseServerViewDistance` | `3` | `2..8` | 常规巡航时服务端当前维度视距 |
| `highSpeedServerViewDistance` | `2` | `2..cruiseServerViewDistance` | 超高速巡航时服务端当前维度视距 |
| `highSpeedViewEnterBlocksPerTick` | `5.0` | `enterSpeed..128.0` | 切入 `highSpeedServerViewDistance` 速度阈值 |
| `highSpeedViewExitBlocksPerTick` | `4.0` | `enterSpeed..highSpeedViewEnter` | 退出极窄视距速度阈值 |
| `highSpeedViewExitStableTicks` | `60` | `1..400` | 退回 `cruiseServerViewDistance` 前需稳定的 tick 数 |
| `cruiseServerSimulationDistance` | `6` | `5..32` | 巡航期间服务端模拟距离 |
| `vssScanIntervalTicks` | `1` | `1..10` | 巡航期间 VSS 走廊扫描间隔 |
| `groundMoveScanIntervalTicks` | `5` | `1..20` | 地面走路/跑步时 VSS 扫描间隔（`20` 为原版默认） |
| `groundMoveScanSpeedBlocksPerTick` | `0.05` | `0.0..4.0` | 触发地面快扫的最低水平速度 |
| `recoveryStableTicks` | `200` | `0..400` | 停飞后恢复期稳定倒计时（默认 10 秒） |
| `restoreStepTicks` / `restoreViewStep` / `restoreSimulationStep` | `10` / `2` / `1` | — | 渐进恢复步进参数 |
| `freezeClientLightMeshUpdatesDuringCruise` | `true` | `boolean` | 巡航期间延迟客户端光照 Mesh 重建 |
| `lightMeshRetainRadiusChunks` | `6` | `2..12` | 光照保留半径（区块） |
| `lightMeshRecoveryBatchPerTick` | `12` | `1..64` | 恢复期每 tick 排空光照更新批大小 |
| `lightMeshQueueLimit` | `8192` | `256..32768` | 光照延迟队列上限 |

## 4. Voxy 渲染、细分与单级 LOD

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `useVoxyOnlyTerrainDuringCruise` | `true` | 巡航期间启用 Voxy-Only 地形策略 |
| `pauseSodiumTerrainBuildsDuringVoxyOnly` | `true` | Voxy-Only 期间暂停 Sodium 地形构建 |
| `enforceNormalVoxySubdivisionSize` / `normalVoxySubdivisionSize` | `true` / `80.0` | 非巡航基准 Voxy 细分值 |
| `tuneVoxySubdivisionDuringCruise` / `dynamicVoxySubdivisionDuringCruise` | `true` / `false` | 巡航期启用细分覆盖；默认关闭动态 FPS 调节，固定为 `180.0` |
| `cruiseVoxySubdivisionSize` / `Minimum` / `Maximum` | `180.0` / `180.0` / `180.0` | 巡航期间细分大小与区间 |
| `lockSingleVoxyLodDuringCruise` / `cruiseVoxyLockedLodLevel` | `true` / `2` | 巡航期间锁定 Voxy GPU 遍历为单一 LOD（`0..4`） |
| `protectVoxyWaterLodSeamsDuringCruise` | `false` | 水面接缝动态细分保护（默认关闭） |

> **注意**：`CruiseConfig` 中仍保留 `unreadyChunkSpeedCapBlocksPerTick`、`readinessProbeChunks`、`readinessSafetyBlocks`、`readinessReactionTicks`、`minimumCruiseSpeedBlocksPerTick`、`readinessBrakeStrength` 等 0.1.15 历史字段以维持 JSON 反序列化兼容，当前运行时不再执行前向刹车逻辑。

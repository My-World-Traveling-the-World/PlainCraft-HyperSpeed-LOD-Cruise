<div align="center">

# 🚀 云游四海 · 超高速飞行 LOD 巡航

### PlainCraft HyperSpeed LOD Cruise

在翅膀高速飞行期间动态降载服务端真实视距、冻结客户端光照网格重建并锁定 Voxy 单级 LOD 的客户端联动优化模组。

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)
![Fabric Loader](https://img.shields.io/badge/Fabric_Loader-%3E%3D0.18.4-DBD0B4?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square)
![Mod ID](https://img.shields.io/badge/Mod_ID-plaincraft__hyperspeed__lod__cruise-4A90E2?style=flat-square)
![Version](https://img.shields.io/badge/Version-0.2.4--honest--version-7B68EE?style=flat-square)
![Environment](https://img.shields.io/badge/Environment-Client_Only-F5A623?style=flat-square)
![License](https://img.shields.io/badge/License-%E6%9C%AA%E5%A3%B0%E6%98%8E-lightgrey?style=flat-square)
[![GitHub Stars](https://img.shields.io/github/stars/My-World-Traveling-the-World/PlainCraft-HyperSpeed-LOD-Cruise?style=flat-square)](https://github.com/My-World-Traveling-the-World/PlainCraft-HyperSpeed-LOD-Cruise/stargazers)
[![GitHub Issues](https://img.shields.io/github/issues/My-World-Traveling-the-World/PlainCraft-HyperSpeed-LOD-Cruise?style=flat-square)](https://github.com/My-World-Traveling-the-World/PlainCraft-HyperSpeed-LOD-Cruise/issues)

[文档中心](docs/README.md) · [配置参考](docs/guide/configuration.md) · [系统集成总览](docs/integration/overview.md) · [已知问题与维护](docs/maintenance/known-issues.md)

</div>

---

## 核心功能与状态

### ✅ 已实现

- **双翅膀模组自动桥接**：启动后优先识别 `wings_ac`，其次兼容 `fantasticwings`；两者均未安装时保持安全禁用。建议同一实例只安装其中一种翅膀模组。
- **速度滞回状态机与服务端维度级视距隔离**：基于 `enterSpeedBlocksPerTick`（`0.75`）/ `exitSpeedBlocksPerTick`（`0.5`）判断进入与退出巡航，仅调整玩家所在维度的 `ServerChunkCache` 视距（默认 `3`，超高速 `>= 5.0` b/t 降为 `2`），不修改 `PlayerList` 视距也不广播半径包，避免 Sodium 重建工作线程。
- **Voxy 单级 LOD 巡航与细分锁定**：超速期间将 Voxy 细分固定为 `180`（普通基线 `80`），并锁定在单一 `LOD 2` 防止远景边界随镜头跳动；可选启用 Voxy-Only 地形与暂停 Sodium 地形构建。
- **客户端光照网格延迟重建**：巡航期间冻结客户端光照 Mesh 更新，停止超速后按 `lightMeshRecoveryBatchPerTick`（`12`）分批恢复。
- **VSS 前向走廊与地面快扫**：巡航期维持 3×6 前向走廊（`vssScanIntervalTicks=1`），并在地面移动时将 VSS 默认 20 tick 扫描缩短为 `groundMoveScanIntervalTicks=5`（速度 `>= 0.05` b/t 触发）。
- **本地玩家模型与相机保护**：在低真实视距下独立保活本地玩家渲染并强制 EntityCulling 可见，支持强切第三人称视角与 Leawind 视角兼容。
- **下游世界生成压制**：巡航 CPU 保护期通过 Mixin 抑制 `StreamsReflowing` 投机性网格预取、限制采样线程池并阻止 `Tan's Huge Trees` 新巨树放置；Chunky 活动或收尾期间自动退让不启用巡航。
- **RoadWeaver 标准契约信号**：注册 `RoadLoadSignals`（`ownerId="hyperspeed"`, `LoadKind.CRUISE`）与 `CruiseSignals`（`ownerId="hyperspeed"`）供 RoadWeaver、C2ME QoS 与 Chunky AutoGen 读取。

### 🧪 实验性

- **水面接缝动态细分保护**（`protectVoxyWaterLodSeamsDuringCruise`，当前默认关闭 `false`）：采样水面生物群系与高度图，动态限制水面附近的 Voxy 最大细分上限。

### ⚠️ 已知限制

- 本模组为**仅客户端**（`environment: client`）且主要面向单人整合端集成服务端；不提供前向碰撞探测或自动刹车，接近未生成区域或山体前需主动减速。
- **直接 Mixin 强依赖（`require = 1`）**：`StreamPrefetcherCruiseMixin` 与 `LowResGridCruiseMixin` 直接注入 `StreamsReflowing`（含混淆方法 `a(I)V`），但 `fabric.mod.json` 未声明 `streamsreflowing` 为必需依赖，详见 [已知问题与维护](docs/maintenance/known-issues.md)。

---

## 环境与依赖

| 项目 | 要求 / 说明 |
| --- | --- |
| 运行端 | **仅客户端**（`environment: client`） |
| Minecraft / Loader | Minecraft `1.21.1` / Fabric Loader `>=0.18.4`（构建目标 `0.19.3`）/ Java `21` |
| 必需依赖（`depends`） | `roadweaver_api >=1`、`fabric-api >=0.116.13` |
| 隐式运行期要求 | 需存在 `StreamsReflowing`（否则 `require = 1` Mixin 会阻止客户端启动） |
| 建议配合（`suggests`） | `wings_ac` 或 `fantasticwings`（其一）；另有 Voxy、VSS、Sodium、EntityCulling、Tan's Huge Trees 联动 |

---

## 命令与快捷键

- 本模组**不注册游戏内命令或自定义按键绑定**。
- 所有参数均通过配置文件 `config/plaincraft-hyperspeed-lod-cruise.json`（参考根目录 [config-example.json](config-example.json)）管理。

完整配置字段说明请阅读 [配置参考](docs/guide/configuration.md)。

---

## 构建与测试

1. 准备同级目录 `../plaincraft-worldgen-api/api/build/contract/roadweaver-api-contract-named.jar`（可通过 `-PworldgenApiProjectDir=<目录>` 指定）。
2. 指定运行件目录以解析 `compileOnly` 依赖（VSS 0.14.0+ 与 `StreamsReflowing 2.12.8`）：

```powershell
.\gradlew.bat clean build --offline --console=plain -PinstanceModsDir=<minecraft-instance>/mods
.\gradlew.bat selfTest --offline --console=plain -PinstanceModsDir=<minecraft-instance>/mods
```

> `selfTest` 包含 12 个纯逻辑单元测试任务，全部纳入 Gradle `verification` 分组。

---

## 许可证

遵循 `src/main/resources/fabric.mod.json` 声明：**`未声明`**。
---

## 🧩 云游四海生态

本项目属于 **[云游四海（PlainCraft）](https://github.com/My-World-Traveling-the-World)** Minecraft 1.21.1 Fabric 开源模组生态：

- 🌏 **[云游四海组织主页](https://github.com/My-World-Traveling-the-World)** — 全生态 44 个公开模组/组件索引与世界生成架构总览
- 🔌 **[PlainCraft-Worldgen-API](https://github.com/My-World-Traveling-the-World/PlainCraft-Worldgen-API)** — 公共世界生成与负载协同前置契约（`roadweaver_api`）
- 🌊 **[Streams-Reflowing](https://github.com/My-World-Traveling-the-World/Streams-Reflowing)** → 🏯 **[PlainCraft-Great-Wall](https://github.com/My-World-Traveling-the-World/PlainCraft-Great-Wall)** → 🛤️ **[Roadweaver-Remastered](https://github.com/My-World-Traveling-the-World/Roadweaver-Remastered)** — 主世界严格串行生成核心三部曲

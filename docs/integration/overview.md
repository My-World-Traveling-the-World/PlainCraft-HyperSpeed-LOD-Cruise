# 系统集成总览

`plaincraft_hyperspeed_lod_cruise` 在玩家高速飞行时协调客户端渲染、服务端区块视距与周边世界生成模组，避免后台任务抢占导致掉帧或区块空洞。

## 协同架构图

```mermaid
flowchart TB
    Wing["翅膀模组\n(wings_ac / fantasticwings)"] -->|"速度与飞行能力状态"| Ctrl["CruiseController / CruiseState"]
    Chunky["ChunkyBridge\n(反射 AdaptiveChunkController)"] -->|"Chunky 忙碌时禁止进入巡航"| Ctrl
    Ctrl -->|"RoadLoadSignals (CRUISE)"| RW["roadweaver_api"]
    Ctrl -->|"CruiseSignals (保护期/Sodium 线程上限)"| RW
    Ctrl -->|"维度级 setViewDistance(3/2)"| Server["集成服务端 ServerChunkCache"]
    Ctrl -->|"暂停光照网格 & Sodium 构建"| Render["客户端渲染 / Voxy LOD 2"]
    Ctrl -->|"Mixin 限制采样线程 & 取消投机网格"| Streams["StreamsReflowing"]
    Ctrl -->|"Mixin 阻止新巨树放置"| HugeTree["Tan's Huge Trees"]
```

---

## 跨模组协作细节

| 关联模组 | 集成方式 | 行为说明 |
| --- | --- | --- |
| **`roadweaver_api`** | 编译期契约 + 运行期注册 | 注册 `RoadWeaverLoadSignals`（`ownerId="hyperspeed"`, `LoadKind.CRUISE`）及 `CruiseSignalsProvider`（`ownerId="hyperspeed"`），供 RoadWeaver、C2ME QoS 与 `plaincraft-chunky-autogen` 查询巡航保护状态与建议 Sodium 线程上限。 |
| **`plaincraft-chunky-autogen`** | 双向协同 | 巡航端通过 `ChunkyBridge` 反射查询 `AdaptiveChunkController.hasActiveTasks()` / `postTaskStabilizationActive()`，在 Chunky 工作期间避免抢占；Chunky AutoGen 则通过 `CruiseSignalsApi` 在巡航期退让并发。 |
| **`Wings: AC` / `Fantastic Wings`** | 运行期反射自适应 | 优先绑定 `wings_ac`，其次 `fantasticwings`，未安装时自动禁用。 |
| **`Voxy` & `VSS`** | Mixin（Shader/Uniform/Traversal/WarningGuard）+ 走廊控制 | 巡航期锁定单一 `LOD 2` 与细分 `180`，压制越界日志噪音，保持 VSS 3×6 前向走廊，并在地面移动时缩短 VSS 扫描间隔至 `5` tick。 |
| **`StreamsReflowing`** | `@Pseudo` Mixin（`StreamPrefetcherCruiseMixin`, `LowResGridCruiseMixin`）+ 反射调池 | 巡航期收紧 `StreamPrefetcher` 线程池与 `LowResGrid` 采样线程，取消非紧急投机性网格构建。 |
| **`Tan's Huge Trees`** | `TanHugeTreeCruiseGuardMixin`（`ConfiguredFeature.place`） | 当 `CruiseState.isCpuProtectionActive()` 为 `true` 时，拦截类名以 `tannyjung.tanshugetrees` 开头的巨树放置调用。 |
| **`EntityCulling` / `Leawind`** | 桥接与 Mixin | 高速飞行期间维持本地玩家可见性与第三人称相机保护。 |

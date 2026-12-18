# 已知问题与维护说明

## 1. 直接 Mixin 注入 `StreamsReflowing` 与 `Tan's Huge Trees` 风险

- **硬注入风险（`require = 1`）**：`plaincraft-hyperspeed-lod-cruise.mixins.json` 启用了 `"defaultRequire": 1`。其中：
  - `StreamPrefetcherCruiseMixin` 直接注入 `dev.streamsreflowing.worldgen.StreamPrefetcher` 的 `onServerTick` 与 `submitGridBuild`（`require = 1`）。
  - `LowResGridCruiseMixin` 直接注入 `dev.streamsreflowing.core.grid.LowResGrid` 的混淆方法 `a(I)V`（`require = 1`）。
  - `fabric.mod.json` **未**将 `streamsreflowing` 列入 `depends`。因此若在未安装 `StreamsReflowing` 的环境启动、或上游更新导致 `a(I)V` 签名变更，客户端会在启动阶段因 Mixin 注入失败崩溃。
- **包名耦合**：`TanHugeTreeCruiseGuardMixin` 通过 `ConfiguredFeature.class` 拦截并匹配 `feature.getClass().getName().startsWith("tannyjung.tanshugetrees")`，若巨树模组变更包名将导致保护静默失效。

## 2. `ChunkyBridge` 仍依赖类名反射

- `ChunkyBridge.java` 仍通过 `Class.forName("local.plaincraftchunkyautogen.AdaptiveChunkController")` 检测 Chunky 活动与收尾期，尚未迁移到 `ChunkyRuntimeApi`（`ChunkyRuntime` 契约目前仅暴露 `hasActiveTasks()`，未包含 `postTaskStabilizationActive()`）。

## 3. 版本号与历史部署脚本漂移

- `gradle.properties` 中当前版本为 `0.2.4-honest-version`，而仓库内多份历史部署脚本（`deploy.py`、`deploy_voxy_*.ps1`）仍写死旧版本（如 `0.1.25-local`、`0.1.26-local`、`0.1.29-local`）。
- 根目录部署与辅助脚本（`build.gradle` 默认 `instanceModsDir`、`deploy.py`、`prepare_compile_libs.py`、`deploy_voxy_*.ps1`）包含开发机本地绝对路径（部分位于 Base64 字符串中）；跨环境构建时请显式传参 `-PinstanceModsDir=<目录>`、`-PvssJar=<jar>`、`-PstreamsJar=<jar>`。
- `deploy.py` 与 `prepare_compile_libs.py` 仍引用已废弃的 `vss-performance-patch-*.jar`，而 `build.gradle` 已更新为适配官方 VSS `0.14.0+`。

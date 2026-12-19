# 已知问题与维护说明

## 1. B05 河流可选联动与巨树保护

- **缺少河流目标类时**，`StreamPrefetcherCruiseMixin` 和 `LowResGridCruiseMixin` 均通过 `@Pseudo` 与字符串类名声明目标。Mixin 0.8.7 跳过缺失目标，反射桥也处理找不到类的情况。构建时通过 `modCompileOnly` 提供河流 JAR。
- **目标类存在时**，每个注入点均要求至少命中一次（`require = 1`）。2026-12-18 用 `javap -p -s` 对照巡航 `0.2.4-honest-version` 和河流 `2.12.8-fix19` 构建包，确认 `StreamPrefetcher.onServerTick` 的入口与返回回调、`submitGridBuild` 的参数、`LowResGrid.a(I)V` 的方法签名匹配。升级前应复查，特别是混淆方法改名或签名变化可能导致加载失败。
- **待验证**。分别在单装与合装环境检查客户端启动、巡航限流和退出恢复。河流预取池上限为 1 或 2 时，`StreamsRuntimeBridge` 仅查找上限大于 2 的线程池，可能跳过限流。后续应核对低核心数设备上的调池效果并保留紧急池。
- **包名耦合**：`TanHugeTreeCruiseGuardMixin` 通过 `ConfiguredFeature.class` 拦截并匹配 `feature.getClass().getName().startsWith("tannyjung.tanshugetrees")`，若巨树模组变更包名将导致保护静默失效。

## 2. `ChunkyBridge` 仍依赖类名反射

- `ChunkyBridge.java` 仍通过 `Class.forName("local.plaincraftchunkyautogen.AdaptiveChunkController")` 检测 Chunky 活动与收尾期，尚未迁移到 `ChunkyRuntimeApi`（`ChunkyRuntime` 契约目前仅暴露 `hasActiveTasks()`，未包含 `postTaskStabilizationActive()`）。

## 3. 版本号与历史部署脚本漂移

- `gradle.properties` 中当前版本为 `0.2.4-honest-version`，而仓库内多份历史部署脚本（`deploy.py`、`deploy_voxy_*.ps1`）仍写死旧版本（如 `0.1.25-local`、`0.1.26-local`、`0.1.29-local`）。
- 根目录部署与辅助脚本（`build.gradle` 默认 `instanceModsDir`、`deploy.py`、`prepare_compile_libs.py`、`deploy_voxy_*.ps1`）包含开发机本地绝对路径（部分位于 Base64 字符串中）；跨环境构建时请显式传参 `-PinstanceModsDir=<目录>`、`-PvssJar=<jar>`、`-PstreamsJar=<jar>`。
- `deploy.py` 与 `prepare_compile_libs.py` 仍引用已废弃的 `vss-performance-patch-*.jar`，而 `build.gradle` 已更新为适配官方 VSS `0.14.0+`。

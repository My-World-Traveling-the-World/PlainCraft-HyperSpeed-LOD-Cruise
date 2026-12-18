## 变更说明

请简述本次 PR 的改动目的与核心逻辑。

## 影响范围

- [ ] 巡航状态机与视距/Corridor 控制
- [ ] Voxy LOD / 光照网格 / Sodium 调度 Mixin
- [ ] `StreamsReflowing` / `Tan's Huge Trees` / `VSS` 兼容桥
- [ ] RoadWeaver API 信号暴露
- [ ] 文档 / 测试 / 构建脚本

## 自检清单

- [ ] 已运行 `.\gradlew.bat selfTest` 全部 12 项逻辑自测通过
- [ ] 若改动 Mixin 目标（尤其是 `StreamsReflowing` / `Voxy`），已在隔离环境验证注入正常
- [ ] 若修改配置项或默认值，已同步更新 `config-example.json` 与 `docs/guide/configuration.md`
- [ ] 未提交任何 `build/`、`compile-libs/*.jar` 或个人本地路径

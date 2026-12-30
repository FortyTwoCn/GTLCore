# GTLCore 对 GTCEu 5475d72 的适配

该目录针对 GTLCore 1.2.3.2-fix4。请按[GTMThings 构建说明](https://github.com/FortyTwoCn/GTMThings/tree/compat/neoforge-1.21.1-269/compat/gtceu-5475d72)检出三个仓库的 `compat/neoforge-1.21.1-269` 分支，使用共享脚本构建。上层的常规 Gradle 任务不包含这一适配步骤。

- `src` 中的四个 Java 类替换原版的材料图标、标签前缀、原生配方索引和线缆配方处理逻辑。
- `tools/GTLCoreAdapter.java` 在构建期处理 AE2 合成逻辑、网络缓冲区类型、CPU 列表、机器面板参数和 GTCEu 注入点。多方块预览改用 ModularUI 的公开 JEI 访问方法。
- GTL 无限存储使用独立的 `gtlcore_disk_manager` 存档键，以免与 AE2 Things 的 `disk_manager` 冲突。此构建不自动搬迁已有存档中的旧键。
- `resources/gtlcore.mixin.json` 随适配包替换原有 Mixin 清单。AE2WTLib 依赖范围包含 19.6.x。

需要配套的 GTMThings 运行时桥接类。联机前请在服务端和客户端同时更新并验证数据包兼容性。

## 独立服务端修复

[sidefix.1 构建和验证说明](sidefix/README.md)。本版本将五个界面 Mixin 移至客户端。要复现旧版发行文件及其校验值，仍应检出原有的兼容分支。不要把本分支的新版清单与旧的输出摘要混用。

## 天枢终端与 AE2 布局修复

[sidefix.2 的变更、增量编译和验证说明](terminalfix/README.md)。可直接从上一版公开的 5475d72 兼容 JAR 构建，包含 sidefix.1 的专用服务端修复。

## AE2 与 Thunderbolt V2 合成修复

[sidefix.3 的源码构建和验证说明](craftingfix/README.md)。在 sidefix.2 的基础上恢复 MAX_FAST 的算法选择入口和异步计算的逐刻唤醒。

## AE2 合成 CPU 菜单修复

[sidefix.4 的源码构建和验证说明](cpufix/README.md)。在 sidefix.3 的基础上修复 AE2 19.2.20 的暂停操作重名和按钮重叠，统一普通任务的暂停状态。客户端和服务端需同步更新。

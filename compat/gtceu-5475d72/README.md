# GTLCore 对 GTCEu 5475d72 的适配

该目录针对 GTLCore 1.2.3.2-fix4。请按[GTMThings 构建说明](https://github.com/FortyTwoCn/GTMThings/tree/compat/neoforge-1.21.1-269/compat/gtceu-5475d72)检出三个仓库的 `compat/neoforge-1.21.1-269` 分支，使用共享脚本构建。上层的常规 Gradle 任务不包含这一适配步骤。

- `src` 中的四个 Java 类替换原版的材料图标、标签前缀、原生配方索引和线缆配方处理逻辑。
- `tools/GTLCoreAdapter.java` 在构建期处理 AE2 合成逻辑、网络缓冲区类型、CPU 列表、机器面板参数和 GTCEu 注入点。多方块预览改用 ModularUI 的公开 JEI 访问方法。
- GTL 无限存储使用独立的 `gtlcore_disk_manager` 存档键，以免与 AE2 Things 的 `disk_manager` 冲突。此构建不自动搬迁已有存档中的旧键。
- `resources/gtlcore.mixin.json` 随适配包替换原有 Mixin 清单。AE2WTLib 依赖范围包含 19.6.x。

需要配套的 GTMThings 运行时桥接类。联机前请在服务端和客户端同时更新并验证数据包兼容性。

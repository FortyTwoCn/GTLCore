# GTLCore 1.2.3.2-fix4 · sidefix.4

适用于 GTCEu 5475d72、NeoForge 21.1.269、AE2 19.2.20。客户端和服务端应一起替换 GTLCore。沿用原模组 ID 和内部版本，文件名以 `sidefix.4.jar` 结尾。无需改配置或转换存档。

## 合成 CPU 菜单

- AE2 19.2.20 在 `CraftingCPUMenu` 注册了 `toggleScheduling`，从终端进入的 `CraftingStatusMenu` 也会调用该构造器。GTLCore 改用 `gtlcore_toggleJobSuspended`，单任务操作的注册和发送使用同一个常量。AE2 的暂停、取消、选择 CPU 以及 GTLCore 的全部暂停、全部取消操作均保留。
- 普通任务使用 AE2 的 `ExecutingCraftingJob.suspended`，由 AE2 保存和读取已有的 `suspended` 存档字段。GTLCore 的虚拟 CPU 和图合成任务继续使用各自的暂停接口。
- GTLCore 能暂停当前 CPU 时显示自带按钮，并隐藏同位置的 AE2 按钮。切换到其他 CPU 后恢复 AE2 按钮的可见性，启用状态仍由 AE2 决定。这样可保留闪电科技等扩展对原生操作的处理。旧版没有原生按钮时仍可使用 GTLCore 按钮。
- AE2 19.2.20 增加了普通任务的暂停字段。为兼容主项目针对旧版 AE2 的编译，本目录单独提供适配该字段的 `ExecutingCraftingJobMixin`。

## 构建

准备 Python 3.8 或以上版本、JDK 21、专用服务端的 `libraries`、包含 AE2 19.2.20 的 `mods` 和 [sidefix.3](../craftingfix/README.md)。输入 JAR 的 SHA-256 为 `c2aeb4f52c061bef9c5757f751ee4dfef252d22b0d3e8fad11385aa7bff211d4`。在仓库根目录运行以下命令，使用单独的输出目录。

```text
python compat/gtceu-5475d72/cpufix/build.py --jdk "<JDK 21>" --libraries "<libraries>" --mods "<mods>" --base "<sidefix.3 JAR>" --output "<输出目录>"
```

脚本同时编译常量类、菜单、界面和任务 Mixin，检查 JAR 中双方的操作名、暂停字段与控件切换，并逐项验证其余内容与输入一致。保留 sidefix.3 的 MAX_FAST 与 Thunderbolt V2 适配。

专用服务端缺少 Minecraft 客户端类。`test/client` 提供编译所需的最小接口和无图形测试控件。测试核对新增的方法调用，执行成品中的按钮切换方法。测试类及控件均不进入发行包。

## 联机复核

1. 在已供电的 ME 网络分别直接打开合成 CPU 和从终端进入合成状态，检查两个入口能否打开，日志中应无 `Duplicate client action registered: toggleScheduling`。
2. 提交普通任务并暂停，确认进度停止。保存后重载世界，核对暂停状态，再恢复和取消。测试开始新任务，确认可再次暂停。
3. 在状态界面切换普通 CPU、超限演算阵列的虚拟 CPU 和其他扩展提供的 CPU，确认每次只显示一套单任务暂停操作。检查暂停、恢复、全部暂停和全部取消，确认取消按钮和选择 CPU 功能正常。

# GTLCore 1.2.3.2-fix4 / NeoForge 21.1.269 · sidefix.3

适用于 GTCEu 5475d72、AE2 19.2.20 和 Thunderbolt Core 2.1.0。沿用 sidefix.2 的模组 ID、版本号、界面、网络协议和注册项。没有新增 Thunderbolt 依赖。

## 修复内容

- `CraftingCalculation.run()` 保留一处直接的 `computePlan()` 调用。Thunderbolt 的 `@WrapOperation` 可以在所有计算模式中选择算法和回退到 AE2。MAX_FAST 的计时在调用前启动，并在 finally 中记录，保留原有缓存和诊断逻辑。
- 计算开始时向 AE2 的 `TickHandler` 注册。Thunderbolt 请求等到下一刻时，`simulateFor()` 在同一个监视器上恢复运行标志、通知等待线程并立即返回。主线程无需等待计算完成。任务结束后，下一次检查返回 false，由 AE2 移出队列。

保留 `config/gtlcore.yaml` 中的原有选项即可。

```yaml
ae2CalculationMode: MAX_FAST
ae2CraftingEngine: LEGACY
```

在 ME 网络上选择 Thunderbolt V2。这里的 `LEGACY` 表示使用 AE2 的合成入口，计算模式仍为 `MAX_FAST`。切换到 `GRAPH` 会走另一条规划路径。

## 增量构建

使用 Python 3.8 或更高版本、JDK 21、NeoForge 21.1.269 专用服务端的 `libraries`、含 AE2 19.2.20 的 `mods` 和 GTLCore 5475d72 的 sidefix.2。输入 JAR 的 SHA-256 为 `ff848cc7f7e9cbb059876c1a2f4acadf4c33987802f94da0e078a390eca5b525`。

在仓库根目录运行，输出目录应与运行中的服务端分开。

```text
python compat/gtceu-5475d72/craftingfix/build.py --jdk "<JDK 21>" --libraries "<libraries>" --mods "<mods>" --base "<sidefix.2 JAR>" --output "<输出目录>"
```

脚本从主源码编译计算 Mixin，在独立 JVM 中检查计算入口、连续两次暂停与唤醒、任务完成后的移除条件。通过后只替换该类和编译器生成的枚举分支表，并验证其余条目与输入一致。输出为 `GTLCore-1.2.3.2-fix4-compat.5475d72-sidefix.3.jar`。测试代码不会打入发行包。

## 运行验证

1. 在独立世界建立供电正常的 ME 网络。先用普通 AE2，再接入 V2 算法提供器。分别请求一级、两级加工样板，核对目标、数量、样板数和缺料列表。
2. 检查 debug.log 中 `[crafting-planner] finished` 的实际选择。接入 V2 后应能看到 `selected=thunderbolt:v2`，原版路径应能看到 `selected=vanilla`。
3. 并发请求可合成和缺料的物品，核对缺料数量。取消一个等待下一刻的 V2 任务，再提交新任务。确保已完成和取消的任务从调度队列清除。

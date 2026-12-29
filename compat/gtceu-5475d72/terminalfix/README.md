# GTLCore 1.2.3.2-fix4 / NeoForge 21.1.269 · sidefix.2

本次修复适用于 GTCEu 5475d72 兼容构建。保留原有模组 ID、内部版本、网络协议、注册项和 sidefix.1 的专用服务端隔离修复。替换旧版 GTLCore 即可，请移除临时模组 qt_tianshu_fix，避免重复处理界面。

## 修复范围

- StyleManagerMixin 只对 AE2 的默认合成确认、合成状态、普通样板终端和 AE2WTLib 的默认无线样板终端这四个完整路径应用 GTL 布局。原来的子串判断误改了天枢和其他附属模组的自定义布局。
- AE2 闪电科技的自定义合成确认界面继承 CraftConfirmScreen，但使用自己的 bookmarkMissing 按钮。GTL 的 favoriteMissing 只在原生 CraftConfirmScreen 上创建。
- 普通无线样板终端先加载 AE2WTLib 的原始无线布局，再合并 GTL 的加工倍率控件。这样能沿用 AE2WTLib 19.6.1 的升级栏，不再引用已移除的 universal_terminal_with_viewcells.json。AE2 内部的 includes 合并不会再次调用公开的 loadStyleDoc 入口。

## 从公开发行文件重建

需要 Python 3.8 或更高版本、JDK 21、已安装 NeoForge 21.1.269 的客户端 libraries、AE2 19.2.20 和 LDLib 1.0.41-sidefix.1。输入为以下两种 GTLCore 文件之一。

| 输入文件 | SHA-256 |
| --- | --- |
| [原始 5475d72 兼容包](https://github.com/FortyTwoCn/GTLCore/releases/download/neoforge-1.21.1-1.2.3.2-fix4-compat.5475d72/GTLCore-1.2.3.2-fix4-compat.5475d72.jar) | `aef43da5081e9b2f9e50d9cb7587714398072fce81ce4cf350439da13c749831` |
| 已安装的 sidefix.1 | `1f03467f0cd9fbfcb5f8060e0376da4b17a44a5c736e1c596c5c22ed9e02b608` |

在仓库根目录执行以下命令。将路径参数替换为本机路径，选择新的输出目录。

```text
python compat/gtceu-5475d72/terminalfix/build.py --jdk "<JDK 21>" --libraries "<libraries>" --mods "<mods>" --base "<旧版 GTLCore JAR>" --output "<输出目录>"
```

脚本使用 javac 从主源码增量编译两个 Mixin，运行 16 项路由测试并重新打包。它复用之前的 GTCEu 兼容层，读取主工程中的无线样板界面资源。若输入为原始兼容包，还会带入 sidefix.1 的客户端 Mixin 清单。脚本在输出前检查所有 JAR 条目，只允许上述变更。常规 Gradle 构建不会自动运行这套发行适配流程。

## 验证要点

1. 无线和有线天枢样板界面应保留 modeTabButton4、modeTabButton5 及闭环和全能控件。
2. 打开普通 AE2 样板终端或普通无线样板终端，应保留 GTL 的六个加工倍率按钮。无线界面的升级栏应能正常加载。
3. 合成确认界面分别检查 AE2 原生布局和闪电科技自定义报告。不能把任一布局的专用按钮注入另一种界面。
4. 测试终端若还没有绑定 ME 网络，界面会显示未连接。实际编码测试需要先把终端与可用网络绑定。

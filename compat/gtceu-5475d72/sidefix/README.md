# 量子科技 GTL 独立服加载修复 · sidefix.1

适配 Minecraft 1.21.1、NeoForge 21.1.269 和 JDK 21。三个包分别修复各自的客户端类引用，与 OrdinarySpace 是否安装无关。此版本面向已测试的独立服务端。客户端保留原件。

## 部署与回退

1. 停服并备份。检查目标服务器上三个模组的文件 SHA-256，和下表的原件值一致再替换。文件名可以有不同的中文前缀。
2. 将这三个旧 JAR 移出服务器的 mods 目录，再放入新输出目录中的三份对应模组。每个模组 ID 只保留一个启用版本。原有配置、KubeJS 脚本、配方、客户端和存档都保留。若有跨服同步工具，按服务器角色配置分发文件。
3. 重启并检查控制台、logs/latest.log 与 KubeJS 日志。若需要回退，停服后将三份修复包移出 mods，再放回备份的原件。

| 原件 | 文件 SHA-256 |
| --- | --- |
| GTLCore 1.2.3.2-fix4-compat.5475d72 | `aef43da5081e9b2f9e50d9cb7587714398072fce81ce4cf350439da13c749831` |
| GTCEu 8.0.0-local.5475d72 | `51c67d121d77d65c6e5e9118460b8ae1d1c07fd4875cc88b3eb913caf747f527` |
| LDLib 1.0.41 | `2acd41d8f5a26e3e7b7d355e407617a8e9f1e5410ce85d3e031acc2fe4442de9` |

修复包保留原模组 ID 和内部版本号，文件名追加 sidefix.1。需要重建之前的 GTL 兼容套件时仍使用它原先指定的输入 JAR，再执行此次修复。不要把修复版 JAR 当成旧构建任务的原始输入。

## 调用路径与改动

- **GTLCore** 的 `ae2.gui.ProcessingEncodingPanelMixin` 用到 `Button$OnPress`。Mixin 在专用服校验内部类时解析了这个客户端接口。将该项与另外四个以 AE2 或 ExtendedAE 客户端类为目标的界面 Mixin 从共用列表移动到 client 列表。保留服务端的菜单、数据包和样板处理逻辑。只有 gtlcore.mixin.json 的内容发生变化。
- **LDLib** 的 LDLibKubeJSPlugin.registerBindings 第 61、67 行注册 DraggableScrollableWidgetGroup 和 SceneWidget。Rhino 扫描方法签名时遇到 GuiGraphics 和 WorldSceneRenderer。为 drawOverlay 和两个私有渲染回调添加 NeoForge 的客户端限定注解。保留这两个脚本绑定。
- **GTCEu** 的 GregTechKubeJSPlugin 注册 GTItems 等类时触发同一条反射路径。GTItems 的物品模型回调引用 ClientLevel，另有颜色回调引用 ItemColor 和 BlockColor。为 GTItems、FluidBuilder、GTMaterialBlocks、GTMaterialItems、GTMachineUtils 中的 13 个私有合成方法补上相同的注解。没有更改格雷物品、材料和配方注册。
- 没有修改 Rhino 或 KubeJS，未过滤日志。修复前控制台中部分失败后会回退到另一种反射方式，重复记录同一客户端类型。

## 如何重建

修复工具源码包含 ClientMethods.java、build.py 和校验工具 VerifyClientMethods.java。使用 Python 3.8+ 和 JDK 21，输入为上表的三个 JAR。ASM 来自 NeoForge 服务器目录下的 libraries/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar。指定新的空路径作为输出，脚本不覆盖原文件。

```text
python -X utf8 build.py --jdk "<JDK 21 根目录>" --asm "<asm-9.10.1.jar 路径>" --core "<GTLCore 原件路径>" --gt "<GTCEu 原件路径>" --ld "<LDLib 原件路径>" --output "<新输出路径>"
```

工具会检查原件哈希、已知方法签名和变更条目，版本不符时停止。重新压缩的时间戳会影响整包校验值。VerifyClientMethods 需要 ASM、ASM Tree 和 ASM Util，参数依次为原 JAR、目标 JAR、预期注解数，GTCEu 使用 13，LDLib 使用 3。校验时仅剔除新增的注解，再对全部变化类的结构和指令做比较。

## 源码分支与验证

本目录是对已发行文件的精确修复工具。主工程的两个 Mixin 配置已同步修改。原版兼容构建的校验值仍对应旧版清单，重建原件时请使用三个仓库的历史分支 \`compat/neoforge-1.21.1-269\`。请勿对已修复的 JAR 重复运行修复工具。

从 Java 源码开发时参考 [GregTech-Modern 1.21](https://github.com/FortyTwoCn/GregTech-Modern/tree/1.21) 和 [LDLib-MultiLoader 1.21](https://github.com/FortyTwoCn/LDLib-MultiLoader/tree/1.21)。这两个源码分支通过隔离客户端回调实现修复，不依赖编译器生成的 Lambda 序号。这里的工具只用于表中限定的旧版输入。

工具使用路径和解压内容摘要核验三个输出。另有可选的 \`verify_bindings.js\`，可放入临时测试服务器的 \`kubejs/server_scripts\` 目录，检查 7 个脚本绑定和格雷电动马达条目。不要把它当作生产脚本安装。

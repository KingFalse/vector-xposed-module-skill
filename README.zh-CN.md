# Vector Xposed Module Skill

[English](README.md)

这是一个适用于 Codex 和 Claude Code 的 skill，并内置 Android 模板，用于构建现代 Vector/LSPosed `libxposed` 模块。

内置模板会创建一个最小 Xposed 模块：当模块注入到已配置作用域的应用后，会弹出 Toast，并使用 `VectorToastModule` tag 写入 logcat，方便确认注入是否成功。

当 Frida Java 环境不可用或不稳定时，它也可以作为自动化调试的替代路径，通过真实 Xposed 模块完成注入验证，而不是依赖交互式 Frida 会话。

## 安装

Codex 安装方式：将仓库克隆到 Codex skills 目录：

```bash
git clone https://github.com/KingFalse/vector-xposed-module-skill.git ~/.codex/skills/vector-xposed-module-skill
```

Claude Code 安装方式：将仓库克隆到 Claude skills 目录：

```bash
git clone https://github.com/KingFalse/vector-xposed-module-skill.git ~/.claude/skills/vector-xposed-module-skill
```

> [!NOTE]
> 当前只在 macOS 上开发和验证。
>
> 可以通过安装 Android Studio 来安装 Android SDK 34+。
>
> 可以通过 Homebrew 安装 JDK 17：`brew install --cask temurin@17`。
>
> 还需要 JDK 17、一台已 root 的 Android 手机，以及 version code 不低于 `3043` 的 [Vector](https://github.com/JingMatrix/Vector) 流水线版本。

## 能力

这个 skill 可以让 Codex、Claude Code 或其他兼容的 AI agent 按固定流程完成：

- 基于可工作的 Android 模板创建现代 Vector/LSPosed 模块。
- 添加必需的 `META-INF/xposed/module.prop` 和 `META-INF/xposed/java_init.list`。
- 保留启动时 Toast 和 logcat 注入成功证明，方便用户直接确认模块是否生效。
- 避免把 `io.github.libxposed` stub 类错误打包进 APK。
- 检查本机构建依赖，包括 JDK 17、Android SDK 和 Gradle Wrapper。
- 通过确定性的辅助脚本构建 debug APK。
- 通过 `adb` 把 APK 安装到已 root 的 Android 设备。
- 在修改模块状态前检测 Vector CLI 支持和版本。
- 当 Vector CLI 支持时，自动启用、禁用模块并修改作用域。
- 当 Vector CLI 缺失或版本过旧时，给出明确的手动操作提示。

## 包含内容

- `SKILL.md`：适用于 Codex 和 Claude Code 的 skill 指令。
- `references/vector-api-notes.md`：Vector API 说明、打包检查和 Vector CLI 行为记录。
- `assets/vector-toast-template/`：Android 模块模板。
- `assets/vector-toast-template/preflight.sh`：检查 JDK、Android SDK、Gradle，可选检查 adb/root/Vector CLI。
- `assets/vector-toast-template/build_debug.sh`：带环境检查的 debug APK 构建脚本。
- `assets/vector-toast-template/install_and_scope.sh`：安装 APK，并在支持时通过 Vector CLI 启用模块和配置作用域。
- `.github/workflows/release.yml`：手动发布 GitHub Release 的 GitHub Actions workflow。

## 依赖要求

构建要求：

- macOS 主机环境。Linux 和 Windows 暂未验证。
- JDK 17。macOS 下模板脚本会自动识别 `brew install --cask temurin@17` 的 Homebrew 安装路径。
- Android SDK，包含 `platforms/` 和 `build-tools/`。
- 模板已包含 Gradle Wrapper（`Gradle 8.7`）。

设备自动化要求：

- `adb` 在 `PATH` 中。
- 已授权的 Android 设备。
- 可通过 `adb shell su -c` 获取 root 权限。
- Vector CLI 位于 `/data/adb/lspd/cli`。
- Vector version code `>= 3043` 时才支持自动启用模块和修改作用域。

如果 Vector CLI 不可用，或版本低于 `3043`，APK 仍可安装，但需要用户在 Vector/LSPosed Manager 中手动启用模块并配置作用域。

## 验证

启动目标应用并检查 logcat：

```bash
adb logcat -d | grep VectorToastModule
```

预期日志包含：

```text
VectorToastModule: hooked Application.attach for package=<target.pkg>
VectorToastModule: injected package=<target.pkg> process=<target-process>
```

目标应用应显示：

```text
Vector 注入成功: <target-package>
```

## 致谢

- [Vector](https://github.com/JingMatrix/Vector)：提供现代 runtime 和 CLI 工作流。
- [LSPosed](https://github.com/LSPosed/LSPosed)：提供原始 LSPosed 框架和兼容模型。
- [libxposed](https://github.com/libxposed/api)：提供现代 Xposed 模块 API。

## 联系

扫码加入微信群交流：

<img src="assets/contact-wechat.jpg" alt="微信群二维码" width="360">

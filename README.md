# 小蓝ADB

> **本项目是 [Dirty2Adb](https://github.com/songxun325/Dirty2Adb) 4.7 的修改版，不是原创项目。**
> 核心思路、漏洞利用链与基础原生库均来自原作者和上游开源项目，在此致以最诚挚的感谢与敬意。

## 致谢与原作者

### 原作者

- **青** —— [Dirty2Adb](https://github.com/songxun325/Dirty2Adb) 原作者。
- **[@diabl0w](https://github.com/diabl0w)** —— [DFRoot](https://github.com/diabl0w/DFRoot) 原作者。

### 参考与致谢

- **抖音「靠脸吃饭差点饿死」（日志署名：阡绮）** —— Dirty2Adb 的视频 / 思路参考（见上游 README）。
- **[mitschud/DirtyFrag](https://github.com/mitschud/DirtyFrag)** —— DirtyFrag（CVE-2026-43284）漏洞利用。
- **[combeng6th/DirtyInit](https://github.com/combeng6th/DirtyInit)** —— init 注入 / `property_service` 思路参考。
- **[RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku)**、**[rushirampise/Shizuku-Next](https://github.com/rushirampise/Shizuku-Next)**、**[Order52/shizuku-termux](https://github.com/Order52/shizuku-termux)** —— Shizuku 及免电脑启动参考。

> 小蓝ADB 的修改部分（界面、交互、自动修复、关闭流程、GPL 声明与开源整理等）同样以 **GPL-2.0** 发布。
> 如果原作者认为本修改版有任何不妥，欢迎通过 Issue 联系，我们会第一时间调整或下架。

## 这是什么

小蓝ADB 是一个 Android 免 Root 开启 **ADB TCP 5555** 的小工具：

- 通过 DirtyFrag 漏洞在 `init` 上下文临时把 `adbd` 切到 `127.0.0.1:5555`；
- 让 Shizuku 可以走 ADB 模式启动，无需电脑；
- 支持一键开启 / 关闭，并带有守卫文件 `/dev/xo`、`/dev/xc` 清理与自动修复逻辑；
- 应用内自动检测新版本并通过系统安装器更新（需自行配置蒲公英密钥，见下文）。

## 系统要求

- **仅 arm64-v8a**（64 位）
- **Android 12+**（API 31），targetSdk 37
- 内核需存在对应漏洞；未命中目标内核 / 机型，或厂商已修补时不会生效
- 重启后失效，需要重新运行

## 功能与版本

当前版本：**4.7.20**（versionCode 427，包名 `xiaolan.root`）

- 4.7.20：重构底部日志框位置，原作者 / 许可信息移至页面最底部，8sp 浅灰显示，可点击查看完整 GPL-2.0 许可。
- 4.7.19：加入 GPL-2.0 开源声明、原作者标注，并将完整许可文本内置于 APK。
- 4.7.18：开启失败原因写入日志（返回码、端口属性、adbd 状态、守卫原因），自动清理 `/dev/xo` 并重试开启；修复关闭流程在 5555 已关闭时提前退出、导致无法清理守卫的问题。
- 4.7.16：水滴质感按钮动画。
- 4.7.13 ~ 4.7.16：应用内自动更新、版本号显示等。
- 更早版本：见 [上游 Dirty2Adb](https://github.com/songxun325/Dirty2Adb) 与 Release 记录。

## 开源许可

本项目依据 **GNU General Public License v2.0（GPL-2.0）** 开源发布，不提供任何担保。

- 完整许可文本见仓库根目录 [`LICENSE`](LICENSE)，APK 内也内置了同一份文本（`assets/LICENSE`）。
- 各 Java 源文件头部均保留 GPL-2.0 与原作者注释。
- 原作者版权归 **青**、**@diabl0w** 及上游各项目作者所有；本仓库仅包含修改部分的代码与构建脚本。

## 源码与目录结构

```text
.
├── AndroidManifest.xml          # 应用清单（包名 xiaolan.root，版本 4.7.20）
├── LICENSE                      # GPL-2.0 完整文本
├── assets/LICENSE               # 内置到 APK 的 GPL-2.0 文本
├── build.sh                     # 构建脚本（Linux / macOS / Termux 均可）
├── base/libdfroot_orig.so       # 上游 Dirty2Adb 4.7 基础原生库
├── lib/arm64-v8a/               # 构建时生成 / 打包的原生库
├── res/                         # 布局、颜色、图标等资源
├── shell/                       # 448 字节 AArch64 切换 shellcode 源码与补丁脚本
│   ├── shellcode_open.S         # 开启 5555 的 shellcode
│   ├── shellcode_close.S        # 关闭 5555 的 shellcode
│   ├── patch_libs.js            # 将 shellcode 写入基础库并生成开启 / 关闭库
│   └── gen_libs.sh              # 重新汇编 shellcode（需要交叉 binutils）
├── src/xiaolan/root/            # Java 源码
│   ├── MainActivity.java        # 主界面、开启 / 关闭、自动修复、更新检查
│   ├── ExploitRunner.java       # 调用原生库执行利用链
│   ├── BootReceiver.java        # 开机广播（默认关闭）
│   ├── UpdateProvider.java      # 应用内更新 APK 的 ContentProvider
│   ├── IReporter.java           # 日志回调接口
│   └── PrivateConfig.java       # 本地私有配置（蒲公英密钥留空）
└── .gitignore
```

> **原生库说明**：`base/libdfroot_orig.so` 来自上游 Dirty2Adb 4.7 的公开版本；
> `shell/patch_libs.js` 会基于它生成 `libdfroot.so`（开启）与 `libdfroot_close.so`（关闭）。
> shellcode 的 AArch64 汇编源码均在 `shell/*.S` 中，上游 Dirty2Adb 完整工程见
> [songxun325/Dirty2Adb](https://github.com/songxun325/Dirty2Adb)。

## 自行构建

### 依赖

- JDK 8+（推荐 JDK 17 / 21）
- Android SDK Build-Tools：`aapt2`、`d8`、`apksigner`
- `android.jar`（API 31 或更高）
- Node.js（用于生成原生库）

### 普通环境（Linux / macOS）

设置 `ANDROID_JAR` 指向 `android.jar`，然后执行：

```sh
ANDROID_JAR=/path/to/android-sdk/platforms/android-31/android.jar sh build.sh
```

如果 `aapt2`、`d8`、`apksigner` 不在 `PATH` 中，可通过环境变量分别指定：
`AAPT2=/path/to/aapt2`、`D8=/path/to/d8`、`APKSIGNER=/path/to/apksigner`。

### Termux / Android 环境

```sh
TOOLCHAIN_ROOT=/path/to/termux/usr \
ANDROID_JAR=/path/to/android-31.jar \
sh build.sh
```

### 输出

```text
build_local/out/xiaolanADB-4.7.20.apk
```

默认会生成一个仅供测试的本机调试密钥；如需正式签名，请通过 `KEYSTORE`、`KEY_ALIAS`、
`KEYSTORE_PASS`、`KEY_PASS` 指定自己的密钥。**签名密钥与密码不要提交到仓库。**

## 关于蒲公英自动更新

- 自动更新使用蒲公英接口 `https://www.pgyer.com/apiv2/app/check`。
- 由于账号 API Key 属于私有凭据，**本仓库已将其脱敏**：`src/xiaolan/root/PrivateConfig.java`
  中的 `PGYER_API_KEY`、`PGYER_APP_KEY` 默认为空，此时应用会跳过更新检查，其余功能不受影响。
- 如需启用，请填写自己的蒲公英 API Key 与 App Key 后再构建。

## 注意事项

- 本项目依赖内核漏洞，是否生效取决于具体机型、内核版本和安全补丁；失败通常是因为内核已修补或机型不匹配。
- 仅用于学习研究与个人测试，请勿用于非法用途。
- 使用本工具造成的任何直接或间接损失，由使用者自行承担。
- 本工具只临时开放 5555 供 Shizuku 使用，重启后失效。

## 感谢

再次感谢 **青**、**@diabl0w**、**阡绮** 以及 DirtyFrag / DirtyInit / Shizuku 等所有上游项目的作者。
没有他们的工作，就没有小蓝ADB。

# Shizuku 激活（ShizukuAuto）

深色控制台风格：圆角面板卡片 + 发丝线描边、等宽读数、唯一橙色主操作；信号格进度条、编号面板标题、可折叠面板、底栏顶部指示线；带状态刷新、开机自启，启动时静默检查更新。

## 仓库

https://github.com/li20100601/ShizukuAuto （Releases 里放 APK，根目录 `update.json` 作为内置更新清单）

## APK

`ShizukuAuto.apk`（arm64-v8a，minSdk 23 / targetSdk 28，v1.5.6，versionCode 156）。

## 功能

- **本机漏洞激活**：针对本机 5.4.86 内核，使用 DirtyWrap（CVE-2026-145930）页缓存写进入 init 域，写入 `persist.adb.tcp.port=5555` 并重启 adbd，然后启动 Shizuku。仅本次开机注入；只改页缓存，重启还原。
- **无线 / USB 调试**：配对并启动、仅启动、USB 5555；没有 `start.sh` 时自动用新版 Shizuku 的 `libshizuku.so --apk=...` 启动。
- **状态识别**：打开 App / 回到 App 会自动检测 5555 与 `shizuku_server`，状态板显示“已激活 / 未激活 / 待授权”，激活后整块点亮为橙色描边；下方等宽读数显示 5555 端口与机型；点击状态可立即刷新。
- **自动拉起**：检测到 5555 已开但 Shizuku 未运行时，App 自动启动 server；后台 `BootService` 也在开机时尝试拉起。
- **自动打开 Shizuku**：手动激活、自动拉起或开机自启成功后，会自动打开一次 Shizuku 主界面；可用 ADB shell 或直接 Intent 启动。
- **信号格进度条**：42 段小格；运行时亮块扫过，成功时填满，失败时回到起点。
- **小更新 / 大更新**：内置更新源 `https://raw.githubusercontent.com/li20100601/ShizukuAuto/main/update.json`（三个源并发拉取，谁先成功用谁；结果缓存 30 秒）。抽屉里可改自定义地址，留空即用内置源；本地 `Android/data/com.dsh.shizukuauto/files/updates/update.json` 优先。清单里有更高的 `patchVersion` 就只下载 `patchUrl` 指向的 JSON 补丁，覆盖界面文案等键值，不重装 APK；没有补丁但 `versionCode` 更高时，才下载 APK、校验 SHA-256 与签名并走 ADB 或系统安装器。
- **可折叠面板**：无线/USB 调试、快捷入口、待审调用、最近结果、接口说明、注意事项都收在可展开的标题行里，点一下展开/收起，展开状态本地记忆；不常用的不占首屏。
- **底部标签栏**：整幅深色条，顶边橙色指示线随选中项滑动，图标与文字选中转橙；左右方向键可循环切换标签，支持系统“减弱动效”。切换标签时内容整体淡入并上移。
- **日志页**（复制 / 清空）、快捷入口；首次 USB 调试授权会提示勾选“始终允许”。
- **侧边抽屉**：顶栏左上角菜单打开；含版本号、版本码、外观模式（跟随系统 / 浅色模式 / 深色模式）、设备型号、系统版本、内核、架构、包名、补丁版本与签名类型。遮罩渐入、面板滑入、选项交错、标题共享元素式过渡；支持左边缘滑开、抽屉内左滑和返回键关闭，遵循系统「减弱动效」。
- **工程优化**：主线程只构建首屏，其余标签延迟预热；后台任务统一线程池，启动检查延后；R8 压缩与混淆 DEX（131 KB → 103 KB），Java 源码从 4954 行压到 4239 行，冷启动 WaitTime 从 ~400 ms 降到 ~300 ms。

## 更新说明

内置源指向本仓库根目录的 `update.json`，发版时改 `versionCode` / `versionName` / `apkUrl` 并上传同名 Release APK 即可。

1. 更新源格式：
   ```json
   {
     "versionCode": 149,
     "versionName": "1.4.9",
     "patchUrl": "patch.json",
     "patchSha256": "补丁的 SHA-256（可省）",
     "patchVersion": 3,
     "apkUrl": "https://example.com/ShizukuAuto.apk",
     "sha256": "APK 的 SHA-256",
     "notes": "更新说明"
   }
   ```
   小更新只填 `patchUrl` / `patchVersion`，大更新填 `apkUrl` / `sha256`，两者可以同时给。
2. 补丁是一份 JSON，`overrides` 里的键是要替换的界面原文，值是替换后的文案，例如 `{"overrides":{"开始激活":"立即激活"}}`。下载后先按 `patchSha256` 校验，再存到 App 私有目录并重建界面。
3. 小更新不会重新安装，也不需要重新授权；只有 APK 的 `versionCode` 高于当前版本时才走安装流程。
4. 新 APK 必须与当前 APK 使用同一签名证书；校验不通过不会安装。5555 ADB 已授权时用 `adb install -r`，否则提交 `PackageInstaller` 会话按系统弹窗确认。

## 这台设备的限制

设备：HUAWEI FIN-AL60a（HarmonyOS 4，Android 12 底座，SDK 31，内核 5.4.86）。

- 华为移除了无线调试入口（`Settings$WirelessDebuggingActivity` 不存在），无线配对模式不可用。
- 可用路径：**本机漏洞激活**（推荐）或 **USB 5555**。
- 漏洞模式只适用于当前 5.4.86 内核；系统更新后可能失效。
- HarmonyOS 的应用启动管理可能拦截 `BOOT_COMPLETED`；若重启后没有自动启动，请允许 ShizukuAuto 自启动/后台活动。打开一次 App 也会自动检测并拉起 Shizuku。
- 首次 USB 调试授权必须勾选“始终允许”，否则重启后需要重新授权。

## 说明

- 临时 root 是 init 域 uid 0 的代码执行，只用于写端口属性和启动 Shizuku，不是 `su` / KernelSU 常驻 root。
- 同一开机内注入器只安装一次；后台服务检测到 5555 在时直接启动 Shizuku。
- 注入器 `libdwprop.so` 使用 musl 静态编译，避免 glibc 静态二进制在当前 app seccomp 下被 `SIGSYS`。
- 更新源选择顺序：自定义地址 &gt; 本地 `updates/update.json` &gt; 内置 GitHub 源。内置源并发请求，整体最多等 7 秒；成功结果缓存 30 秒，30 秒内重复检查直接返回。

## 本机重新构建

```sh
./build.sh
```

依赖：`android-23` 资源包、`android-35` Java 编译包、`aapt2`、`dx`、`apksigner`、`zipalign`、JDK、`keytool`。

# 栗子漫畫

面向 Mihon 和 Suwayomi-Server 的中文漫画源。支持分类列表、关键词搜索、漫画详情和官方章节图集。章节列表按源站序号显示，图集按接口返回顺序读取。

## 本地构建

使用 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 34.0.0。将 `ANDROID_HOME` 指向 Android SDK 后，在 PowerShell 中运行：

```powershell
.\gradlew.bat :extensions:lizilizi:assembleDebug :extensions:lizilizi:lintDebug
```

命令在仓库根目录执行。调试 APK 位于 `extensions/lizilizi/build/outputs/apk/debug/lizilizi-debug.apk`。在 Android 上安装后，于 Mihon 的扩展列表中信任本地构建。在 Suwayomi-Server 中可通过扩展页上传该 APK。调试签名供本地验证使用。

## 章节授权

在扩展设置中填写自己账户的 JWT。扩展默认仅通过 HTTPS 发送授权。站方线路使用 HTTP 时，只有主动启用「允许通过 HTTP 发送章节授权」才会发送，JWT 此时会以明文经过网络。扩展使用官方章节接口的图集，登录与阅读额度仍由站方管理。

截至 2026-11-30，Suwayomi-Server 2.4.2373 已成功上传、加载扩展并识别扩展设置。离线样本通过列表去重、空搜索、章节 ID 和图片顺序检查。官方 1.1.7 APK 的远程配置指向 `ai.qsmm.fun`，Suwayomi 的实时目录请求在解析该域名时失败。Mihon 真机安装、实时目录和阅读待验证。

协议行为参考 [Walter 的 Venera 栗子漫畫源](https://github.com/Walter498/Walter) 和官方 1.1.7 APK。

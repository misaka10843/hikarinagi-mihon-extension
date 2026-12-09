# Suwayomi / Mihon 扩展

以 Hikarinagi 原仓库为基础维护三个独立扩展，每个扩展分别生成 APK。

| 扩展 | 源码与说明 | 默认版本 | 构建 |
| --- | --- | --- | --- |
| Hikarinagi | [extensions/hikarinagi](extensions/hikarinagi/README.md) | 1.4.5 | 根 Gradle 多模块工程 |
| 栗子漫畫 | [extensions/lizilizi](extensions/lizilizi/README.md) | 1.4.1 | 根 Gradle 多模块工程 |
| Komga | [extensions/komga](extensions/komga/README.md) | 1.6.78 | 独立 Gradle / Keiyoushi 工程 |

保留三个扩展原有的包名、源 ID、配置键和独立版本号。Komga 的上游框架使用更新的编译工具链，因此在同一仓库内保留独立构建。

## 本地构建

Hikarinagi 和栗子漫畫使用 JDK 17、Android SDK 35。Komga 使用 JDK 21、Android SDK 37。Windows 的示例配置：

```powershell
$env:JAVA_HOME = 'D:\PL\java\17'
$env:ANDROID_HOME = 'D:\PL\android-sdk'
.\gradlew.bat :extensions:hikarinagi:testDebugUnitTest :extensions:hikarinagi:assembleDebug
.\gradlew.bat :extensions:lizilizi:assembleDebug :extensions:lizilizi:lintDebug
```

Komga 单独构建并运行 APK 转 JVM 的序列化回归检查：

```powershell
$env:JAVA_HOME = 'D:\PL\java\21'
Push-Location extensions\komga
.\gradlew.bat -I mirrors.init.gradle :src:all:komga:assembleRelease :src:all:komga:lintRelease
.\gradlew.bat -p verification verifySerializers
Pop-Location
```

根目录也提供 `buildAll` 和 `checkAll`：前者构建三个扩展，后者运行 Hikarinagi 单元测试、栗子漫畫 Lint 和 Komga 构建、Lint、序列化回归检查。根工程的 JDK 17 工具链需要已安装。

```powershell
$env:JAVA_HOME = 'D:\PL\java\21'
$env:JAVA17_HOME = 'D:\PL\java\17'
.\gradlew.bat buildAll checkAll
```

| 扩展 | 默认本地产物 |
| --- | --- |
| Hikarinagi | `extensions/hikarinagi/build/outputs/apk/debug/hikarinagi-debug.apk` |
| 栗子漫畫 | `extensions/lizilizi/build/outputs/apk/debug/lizilizi-debug.apk` |
| Komga | `extensions/komga/src/all/komga/build/outputs/apk/release/tachiyomi-all.komga-v1.6.78.apk` |

调试包及未配置正式密钥时的 Komga 发布包使用本地调试签名。不同签名可能导致无法覆盖安装已有扩展，替换前备份宿主数据。

## 发布

GitHub Actions 的 **Build and publish extension APK** 工作流可选择扩展及版本号：Hikarinagi / 栗子漫畫为 `1.4.N`，Komga 为 `1.6.N`。工作流使用现有的四个签名 Secrets：`APK_KEYSTORE_BASE64`、`APK_STORE_PASSWORD`、`APK_KEY_ALIAS`、`APK_KEY_PASSWORD`。

Hikarinagi 继续使用 `v1.4.N` 标签；栗子漫畫使用 `lizilizi-v1.4.N`，Komga 使用 `komga-v1.6.N`。各扩展独立检查版本递增。Komga 发布前必须通过转换后的序列化器回归检查。

## 验证范围

合并后的本地验证结果见 [docs/merge-validation.md](docs/merge-validation.md)。各扩展的登录、限流和历史实测边界保留在各自 README 中。

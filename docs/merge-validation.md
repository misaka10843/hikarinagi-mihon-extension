# 扩展仓库合并验证

日期：2026-12-09。

以 Hikarinagi 仓库为基础，将三个扩展置于 `extensions/`。Hikarinagi、栗子漫畫共享根 Gradle 8.9 / AGP 8.7.3 / Kotlin 2.1.21 工程；Komga 保留 Gradle 9.9.3 / Keiyoushi 工程及 APK 转 JVM 回归工程。原栗子漫畫、Komga 工作目录保留，未提交、推送或发布。

## 源码与身份

- Hikarinagi 的 7 个原 `src/` 文件与 Git HEAD 比较，除行尾标准化外完全一致。
- 栗子漫畫 `src/` 和 Komga 扩展 Kotlin 源文件共 8 个文件与原工作目录逐字节比较，一致。
- 保留包名、源 ID 和配置键；各扩展独立维护版本。
- Komga 上游基线为 `5cd0de3e511efea2951ad827a418ca3759368491`。迁入的公共模块、许可证及贡献说明随独立构建保留，未引入其他漫画源。

## 本地构建与检查

根目录执行 `buildAll checkAll` 成功，使用 JDK 21 启动并通过 `JAVA17_HOME` 定位已安装的 JDK 17。Android SDK 路径为 `D:\PL\android-sdk`。

| 项目 | 结果 |
| --- | --- |
| Hikarinagi | Debug APK 构建成功；4 个单元测试通过，0 failures / 0 errors |
| 栗子漫畫 | Debug APK 构建和 Debug Lint 成功 |
| Komga | Release APK 构建和 Release Lint 成功 |
| Komga 序列化回归 | APK 经 dex2jar 转 JVM 后，17 个生成序列化器检查和书库 JSON 解析、回写通过 |
| 发布工作流 | YAML 可解析，3 段 Bash 脚本语法检查通过 |

工作流支持按扩展选择发布，并沿用原有签名 Secrets。未在 GitHub Actions 上运行签名及发布流程，也未验证宿主中的安装、登录及阅读；这些结果不能由本地编译检查替代。

本地构建日志位于 `merge-build.log`、`merge-all.log` 和 `extensions/komga/merge-komga-*.log`，均被 Git 忽略。APK、Gradle 缓存和测试产物同样不进入版本控制。

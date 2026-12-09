# Komga for Suwayomi

该目录保留独立的 Keiyoushi 构建工程，仅包含 Komga 源及所需公共模块。

- 上游：https://github.com/keiyoushi/extensions-source
- 基线提交：`5cd0de3e511efea2951ad827a418ca3759368491`
- 扩展源码：`src/all/komga/`
- 默认版本：`1.6.78`，发布时可传入 `-PextensionVersion=1.6.N`。
- 上游许可保留在 `LICENSE`。

## Suwayomi 兼容修复

- 禁用 ProGuard 优化，规避设置页初始化时出现的字节码校验错误。
- 设置页不引用 AndroidCompat 未提供的 TextWatcher、Editable 和 Button。
- 登录完成后直接持久化默认书库选择，避免调用占位的多选控件方法。
- Komga 模块的序列化编译依赖固定为 1.7.3，生成 `GeneratedSerializer$DefaultImpls` 静态调用，避开 APK 转 JVM 后的 `InterfaceMethodref` 错误；运行库仍由宿主提供。

## 构建与回归

在本目录中使用 JDK 21 和 Android SDK 37：

```powershell
.\gradlew.bat -I mirrors.init.gradle :src:all:komga:assembleRelease :src:all:komga:lintRelease
.\gradlew.bat -p verification verifySerializers
```

回归工程会读取发布产物的 `output-metadata.json` 自动定位 APK，也接受 `-Papk=<绝对路径>`。它使用 dex2jar 2.4.39 和 Suwayomi 参考实现的转换参数，在 Java 21、kotlinx.serialization 1.11.0 下检查全部 17 个生成的序列化器以及书库 JSON 解析与回写。该检查曾复现 1.6.77 的同类异常，1.6.78 已通过；它不等同于用户完整服务端上的登录和阅读验证。

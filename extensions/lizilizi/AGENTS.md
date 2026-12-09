# 栗子漫畫扩展

- 本项目为 Mihon 和 Suwayomi-Server 提供栗子漫畫源。实现应使用两端都支持的扩展 API。
- [Walter](https://github.com/Walter498/Walter) 是 Venera / Venera-Max 的源，可用于理解接口行为、章节顺序和图片加载。实现前核实实际接口行为，复用上游代码前确认许可。
- 优先验证浏览、搜索、漫画详情、章节列表和图片加载。对章节 ID、章节顺序或图片顺序的改动，使用已知样本核对。记录本地构建和两端加载验证的结果。
- 登录凭证仅从源设置读取。日志、错误消息和测试样本不得包含凭证。遇到登录要求、账户额度或接口错误时，保留可诊断的错误信息。

## 每项功能完成后的自查

- 从用户实际入口检查完整调用链和 diff，确认正常流程以及相关的空响应、失败和重试行为。
- 删除重复逻辑、未使用的代码和无效分支。逐一检查兜底和重试的触发条件，仅保留有明确用途且能验证的路径。
- 检查能否减少多余请求、重复解析和不必要的抽象。有明确收益时直接简化，避免无关重构。
- 默认少写注释和注解。仅在构建、框架或正确性需要时添加注解。注释用于说明代码本身难以表达的协议约束或设计原因。
- 修正自查发现的问题后，重新运行相关验证。

## Commits

- Validate the change before committing. Write commit subjects and bodies in English.
- Use `feat (module): description`, for example `feat (download): stage game preload files`.
- Group changes by complete functionality and review the staged diff.
- Keep build outputs, local settings, downloaded game data, official launcher files and unrelated lock-file changes out of Git.
- Keep official APKs, network captures, credentials and downloaded manga out of Git.
- Push and publish only when requested.

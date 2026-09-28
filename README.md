# Miuix Todo

独立的 Android-first Miuix 待办应用工程。

## 模块

- `app`: 应用入口、依赖组装和根导航。
- `core:model`, `core:domain`, `core:data`: 领域模型、业务接口和数据实现。
- `core:designsystem`: Miuix 主题与共享 UI 组件。
- `core:navigation`: 类型安全路由。
- `core:notifications`: 提醒能力边界。
- `feature:*`: 首页、待办、日历、任务编辑和设置。
- `sync:api`: 后续云同步接口。

`ksu` 和 `example` 仅用于设计参考；删除这两个目录后，`todo` 仍保持独立工程结构。

当前数据实现使用 `InMemoryTaskRepository` 完成 UI 与交互骨架，后续可在 `core:data` 内替换为 Room 实现，不改变 feature 层接口。

当前应用入口已经使用 Room 实现；`InMemoryTaskRepository` 仅作为测试和预览替身保留。

已覆盖的首版能力包括：

- 任务清单、搜索、标签筛选、优先级、截止日期和重复规则
- 子任务创建与完成状态
- 月历浏览、日期任务列表和任务/事件标记点
- 归档、系统通知和精确闹钟权限入口
- 浅色/深色/跟随系统以及动态配色设置
- `sync:api` 拉取/推送协议和 `NoopSyncApi` 占位实现

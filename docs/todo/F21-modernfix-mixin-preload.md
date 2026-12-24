# F21 ModernFix late mixin 预加载

## 功能

- 在客户端初始化阶段（`FMLClientSetupEvent` 的 `enqueueWork`）主动 `Class.forName` 加载 Mixin 目标类，避免 ModernFix 的 `mixin.perf.clear_mixin_classinfo` 在标题画面后于后台线程强制加载尚未加载的 Mixin 目标类，导致 Mixin 应用竞态、崩溃或冻结。
- TML 当前预加载列表仅包含 TaCZ 的 `com.tacz.guns.client.model.BedrockAttachmentModel`（`BedrockAttachmentModelMixin` 的注入目标）。
- 预加载失败仅记录 warn 日志，不阻止客户端启动；未安装 ModernFix 时只是把正常的类加载提前，不影响功能。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczMeshyIntegration.java`：`onClientSetup` 调用 `preloadLateMixinTargets()`；内部 `Class.forName("com.tacz.guns.client.model.BedrockAttachmentModel", true, ...)`，记录成功/失败日志。
- `src/main/java/com/example/taczmeshloader/mixin/BedrockAttachmentModelMixin.java`：对应被预加载的 Mixin 目标类。
- `src/main/java/com/example/taczmeshloader/TacZMeshLoaderMod.java`：客户端 setup 监听器注册入口。

## 当前状态

- 上游 0.3.0 已实现；针对 ModernFix 已知行为做的启动期兼容处理。
- 预加载目标是 TaCZ 1.2.0 的类；依赖 `BedrockAttachmentModel` 只在世界加入时才被 TaCZ 加载的特性。
- 该功能不涉及网格数据或渲染算法，只是 Mixin 类加载时序保护。

## 能否接到 CGC

**结论：针对 TaCZ 目标类，不适用于 CGC（不适用）。**

依据：

- CGC 没有 `com.tacz.guns.client.model.BedrockAttachmentModel`，其配件模型类是 `dev.xcolorful.customgun.client.model.AttachmentModelObject`（以及 `_AttachmentModelRender`），加载时机与 TaCZ 不同；TML 的类名硬编码在 CGC 环境只会加载失败并输出 warn，没有实际作用。
- 若 Mesh Addon 后续对 CGC 的“世界加入后才加载”的类添加 Mixin 并受 ModernFix 并发加载影响，可参考“启动阶段预加载自身 Mixin 目标类”的思路，但应针对实际 CGC 目标类验证，不复用 TaCZ 类名；当前 CGC 侧未发现需要额外预加载的 Mixin 目标，因此不列为迁移项。
- 注意：CGC 与 Mesh Addon 的 Mixin 配置在 `cgcmmesh.mixins.json` / `cgcmmeshclient.mixins.json` 中管理，新增 Mixin 时需确认目标类加载时机和 ModernFix 兼容性；当前仅基于上游代码评估，未做 ModernFix 实机验证。

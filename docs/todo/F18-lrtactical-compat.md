# F18 LRTactical 兼容

## 功能

- 为 LRTactical（`me.xjqsh.lrtactical`）的近战、消耗品、投掷物显示模型接入 `poly_mesh`：将 `MeleeDisplayInstance`、`ConsumableDisplayInstance`、`ThrowableDisplayInstance` 创建 `CustomBedrockModel` 的调用替换为 `LrPolyMeshModel`，确保 AnimationController 绑定到带网格的模型。
- `LrPolyMeshModel` 继承 LRTactical `CustomBedrockModel`，重写 10 参数 `render`，在 cube 渲染后追加 mesh 层（cutout / translucent）；图标上下文与 Screen 渲染下禁用 VBO / 光照层切换。
- `LrDisplayInstanceMixin` 在 `create` 返回时调用 `LrPolyMeshModel.tryLoadPolyMesh(polyModel, pojo.modelLocation(), display.getTexture())`；纹理路径按 LRTactical 约定转换为 `textures/...png`。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/lrtactical/LrPolyMeshModel.java`：继承 `me.xjqsh.lrtactical.client.renderer.model.CustomBedrockModel`；`tryLoadPolyMesh`、`loadPolyMesh`、`render`（10 参数）、`renderPolyMeshLayer`、`LrPartAdapter`；纹理 ResourceLocation 转换。
- `src/main/java/com/example/taczmeshloader/mixin/lrtactical/LrDisplayInstanceMixin.java`：包含 `MeleeMixin`、`ConsumableMixin`、`ThrowableMixin` 三个 `@Pseudo` Mixin；`@Redirect` `new CustomBedrockModel`（新旧 BedrockVersion 两个构造器分支）；`@Inject` `create` RETURN 调用 `tryLoadPolyMesh`。
- `src/main/java/com/example/taczmeshloader/lrtactical/LrPolyMeshInjector.java`：旧版反射注入辅助类；当前源码中未见引用，已被 Mixin 方案取代。
- 共享的 `PolyMeshModel`、`MeshyBuffers`、`ScreenRenderTracker`、`ShaderStateTracker` 见 F01、F09、F12、F11。

## 当前状态

- 上游 0.3.0 已实现三个 LRTactical 显示实例的 mesh 替换；仅在 `poly_mesh` 存在时加载，无网格保留原 `CustomBedrockModel`。
- 依赖 LRTactical 编译期 API（`CustomBedrockModel`、显示实例类）及 TaCZ 的 `BedrockModelPOJO` / `BedrockVersion`；Mixin 使用 `@Pseudo`，LRTactical 未安装时忽略。
- `LrPolyMeshInjector` 当前无调用，迁移时不应保留死代码。

## 能否接到 CGC

**结论：无法直接接入 CGC（阻塞）。**

依据：

- CGC 不包含 LRTactical 兼容或依赖：源码中没有 `me.xjqsh.lrtactical` / `lrtactical` 类或模组检测，CGC 模组 ID 为 `customgun`，而 LRTactical 的显示实例与 `CustomBedrockModel` 面向 TaCZ 体系（`me.xjqsh.lrtactical` 依赖 TaCZ 的模型/物品体系）。TML 的 `LrDisplayInstanceMixin` 目标是 LRTactical 的显示实例类，在未安装 LRTactical 或 LRTactical 不适配 CGC 时无法命中有效调用。
- CGC 的武器/模型体系是 `dev.xcolorful.customgun.client.model.*`、`GunModelObject` / `AnimatedModelObject` / `ModelObject`，没有 LRTactical 的 `MeleeDisplayInstance` 等类；CGC 中也没有 `me.xjqsh.lrtactical` 的兼容入口。Tweaks 仓库同样将 LRTactical 兼容标为阻塞。
- 除非 LRTactical 自身支持 CGC（提供对应显示实例/模型 API）并在 CGC 侧建立兼容入口，否则无法仅由 Mesh Addon 完成接入；当前标记阻塞。

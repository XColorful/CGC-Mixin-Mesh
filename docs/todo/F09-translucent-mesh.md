# F09 半透明 mesh 分层与批量刷写

## 功能

- 将骨骼名（小写后）包含 `translucent` 的 `poly_mesh` 视为半透明网格：先以 `entityCutoutNoCull` 绘制不透明部分，再以 `entityTranslucentCull`（缓存的 `TRANSLUCENT_CULL` RenderType）绘制半透明部分。
- 提供 `MeshyBuffers` 统一缓冲刷写：cutout 优先调用 TaCZ 的 `OculusCompat.endBatch`，否则分别 `endBatch(entityCutoutNoCull)` 与 `endBatch(entityCutout)`；translucent 在 Oculus 下走 `OculusCompat.endBatch`，原版全局 bufferSource 场景下延迟到 `RenderLevelStageEvent.Stage.AFTER_ENTITIES` 统一刷写，其余传入的专用 bufferSource 立即刷写。
- 模板绘制期间（第一人称瞄具等）半透明层必须在模板测试仍生效时立即刷写，不能延迟。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`translucentBones` / `hasTranslucent`（按名称含 `translucent` 判定），`renderWithTranslucentSplit`、`renderCutoutOnly`、`renderTranslucentOnly`、`TRANSLUCENT_CULL`。
- `src/main/java/com/example/taczmeshloader/render/MeshyBuffers.java`：`endBatch`、`flushCutout`、`flushTranslucent`。
- `src/main/java/com/example/taczmeshloader/render/MeshyBatchFlushHandler.java`：记录待刷写纹理，`AFTER_ENTITIES` 阶段批量 endBatch。
- `src/main/java/com/example/taczmeshloader/render/MeshyRenderTypes.java`：定义 `translucentGlass`（无光照/无剔除的半透明玻璃 RenderType），当前源码中未被任何类调用，属于未使用的候选实现。

## 当前状态

- 上游 0.3.0 已实现 cutout / translucent 分层与批量刷写；半透明判定仅依赖骨骼名包含 `translucent`，不读取材质/alpha 数据。
- 批量刷写优化仅适用于原版全局 `Minecraft.renderBuffers().bufferSource()` 且未安装 Oculus、传入缓冲确为同一实例的情况；Oculus 或自定义 bufferSource 时立即刷写。
- `MeshyRenderTypes.translucentGlass` 当前无调用，迁移时不应直接保留死代码。

## 能否接到 CGC

**结论：CGC 没有按骨骼半透明网格的分层能力，可接入但需扩展（待办）。**

依据：

- CGC 只有整把枪级别的透明度开关：`GunDisplayTag.ENABLE_TRANSPARENCY = "enable_transparency"`、`GunDisplay.enableTransparency`，`GunItemRenderer.renderByItem` 按该布尔值在 `entityTranslucent` / `entityCutout` 间选择整个模型的 RenderType；`ModelObject.render` 一次只接受一个 `RenderType`，`StaticBake` / `StaticBakeCache` 的缓存键也按单个 `RenderType` 维度建立，没有按骨骼筛选半透明网格的第二层。
- CGC 没有覆盖多个模型的 translucent 帧级延迟刷写器：`ModelObject` 在渲染结束时通过 `ClientRenderHelper.GL.getModelBufferSource()` 与 `IrisCompat.endBatch(bufferSource)` / `bufferSource.endBatch()` 立即提交；`_AttachmentModelRender.renderModelPart` 同样在每次绘制后立即刷写。与 TML 的 `MeshyBatchFlushHandler` 功能不等价。
- 若 `poly_mesh` 以 `IBedrockCube` 形式接入 CGC（F01），可以在 `ModelObject` / 静态烘焙路径中为半透明骨骼单独生成第二层网格，并在模板状态仍生效时紧接主层提交；需要同时处理 `StaticBake` 的 RenderType 缓存键与第二层渲染顺序，避免 CGC 烘焙缓存只记录单一 RenderType。帧级跨模型批量刷写只能作为额外优化；CGC 当前有静态烘焙减少顶点成本，不必直接照搬 TML 的延迟刷写机制。
- 注意：TML 的 `MeshyBuffers` 依赖 TaCZ `OculusCompat.endBatch`，CGC 对应封装是 `IrisCompat.endBatch` 与 `ClientRenderHelper.GL.getModelBufferSource()`；不要直接复制 TaCZ 兼容类名。未做运行时验证。

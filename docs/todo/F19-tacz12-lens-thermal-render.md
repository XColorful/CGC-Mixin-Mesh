# F19 TaCZ 1.2 新瞄具镜头 / 热成像 / 渲染接口适配

## 功能

- 面向 TaCZ 1.2.0 的渲染接口与镜头系统适配：
  - 重写 TaCZ 1.2.0 最终汇合的 render 重载：枪械 11 参数（含颜色、alpha、`MultiBufferSource`）、配件 9 参数（含 alpha、`MultiBufferSource`）、弹药/方块 10 参数；`IFunctionalRenderer` 同时实现带 `bufferSource` 的 render 版本；使用 TaCZ 传入的缓冲并用 `MeshyBuffers` 刷写（一人称 + Oculus 时可能是 Oculus 手部缓冲）。
  - 热成像兼容：当 `bufferSource instanceof ScopeThermalRenderer.ThermalBuffers` 时禁用 VBO，改走会经过缓冲包装的普通绘制，避免热成像图像中缺少 mesh 枪/配件。
  - TaCZ 1.2 新镜头效果：重画瞄具以重建模板时，`ScopeLensRendererMixin` 拦截 `ScopeLensRenderer.capture` 返回 `true`，避免镜头效果（畸变、色差、暗角、夜视、热成像）被记录两次；`BedrockAttachmentModelMixin` 在 `captureLensBounds` HEAD 调用 `captureLensMeshBounds`，将 mesh ocular 顶点写入镜头范围。
  - 配件模型保留 TaCZ 1.2 的 `ScopeLens` 设置，cube-only 配件不重建模型以免暗视/热成像失效。
- 上述能力均是为 TaCZ 1.2.0 API 变化与其镜头/热成像实现服务的适配。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：11 参数 `render`；`ScopeThermalRenderer.ThermalBuffers` 判断；`reRenderingScope` / `isReRenderingScope`；重画瞄具时 `AttachmentRender.renderAttachment` 新参数调用。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：9 参数 `render`；`captureLensMeshBounds`；ThermalBuffers 判断；`loadPolyMesh` 结合 TaCZ 1.2 部件路径。
- `src/main/java/com/example/taczmeshloader/mixin/ScopeLensRendererMixin.java`：`@Mixin(ScopeLensRenderer)`，`capture` HEAD cancellable 检查 `TaczPolyMeshGunModel.isReRenderingScope()`。
- `src/main/java/com/example/taczmeshloader/mixin/BedrockAttachmentModelMixin.java`：`renderTempPart` 8 参数签名注入；`captureLensBounds` HEAD 注入（`require = 0`）。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAmmoModel.java`、`TaczPolyMeshBlockModel.java`：10 参数 `render`。
- `src/main/java/com/example/taczmeshloader/render/MeshyBuffers.java`：统一使用传入缓冲刷写。
- `src/main/java/com/example/taczmeshloader/mixin/ClientAttachmentIndexMixin.java`：非 mesh 模型直接返回，并保留 `display.getScopeLens()` 传入新模型。

## 当前状态

- 上游 0.3.0 按 TaCZ 1.2.0 实现；`require = 0` 用于防御 TaCZ 后续更新移除方法。
- 热成像缓冲判断与 `ScopeLensRenderer` 都直接引用 `com.tacz.guns.*` 类；`setScopeLens` / `getScopeLens`、`captureLensBounds` 是 TaCZ 1.2 新增接口。
- 这些适配不产生独立的 CGC 功能需求：CGC 的渲染签名、缓冲区策略、瞄具镜头实现与 TaCZ 1.2 不同。

## 能否接到 CGC

**结论：属于 TaCZ 1.2 版本适配，不适用于 CGC（不适用）。**

依据：

- CGC 没有 `ScopeLensRenderer`、`ScopeThermalRenderer` / `ThermalBuffers` 或镜头范围捕获系统：`core/resource/data/data/attachment/_ScopeData.java` 只有 `enableSight`、`enableScope`、`scopeZoomScale`、`scopeViewIndex`、`scopeViewFov`、`scopeZeroing` 字段；`AttachmentDisplay` 没有 `scopeLens`。CGC 瞄具遮罩由 `_AttachmentModelRender.renderOcularAndDivision` 基于 `getBedrockPartCenter` 与 `scopeViewRadiusModifier` 生成圆形 `GL_INVERT` 区域，不是 TaCZ 1.2 的镜头记录/后处理。
- CGC 渲染签名与缓冲体系独立：`GunModelObject.render(PoseStack, ItemDisplayContext, RenderType, light, overlay, ItemStack)`、`AttachmentModelObject.render(..., gunItem, attachmentItem)`、`ModelObject.render(...)` 均不接受 TaCZ 的 `MultiBufferSource` 参数；缓冲统一由 `ClientRenderHelper.GL.getModelBufferSource()` 获取并用 `IrisCompat.endBatch` / `bufferSource.endBatch` 刷写；功能渲染器接口是 CGC `IModelComponentRenderer`，不是 TaCZ `IFunctionalRenderer`。
- 因此 `ScopeLensRendererMixin`、`captureLensMeshBounds`、热成像缓冲分支、TaCZ 1.2 render 重载签名和 `setScopeLens` 均没有 CGC 对应目标。若 CGC 未来实现类似镜头效果，再按 CGC 自身管线重新评估；当前不迁移。

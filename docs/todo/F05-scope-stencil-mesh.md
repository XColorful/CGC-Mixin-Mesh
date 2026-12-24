# F05 瞄具 ocular / division mesh 模板渲染

## 功能

- 将 `poly_mesh` 中名字匹配 `ocular` / `ocular_sight` / `ocular_scope`、`ocular_ring`、`division` / `division_*` 的骨骼纳入瞄具模板渲染流程；普通渲染路径默认排除这些骨骼（`division` 始终排除，第一人称 scope/sight 时隐藏 ocular / ocular_ring）。
- 在 TaCZ `renderTempPart` 的绘制时机（目镜外环、ocular 模板写入、division 准心）临时发射对应网格，复用当时的模板测试状态与绘制缓冲。
- 支持按骨骼子树渲染、仅模板绘制、在骨骼空间渲染、计算子树包围范围，以及第一人称 scope/sight 下通过模板孔（`GL_EQUAL 0`）渲染配件主体网格。
- 提供 `renderSubtreeForStencil`、`renderBonesStencilOnly`、`renderSubtreeInBoneSpace` 等供配件模型与 TSO 使用。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/mixin/BedrockAttachmentModelMixin.java`：在 `renderTempPart` 8 参数版 HEAD 注入，对 `TaczPolyMeshAttachmentModel` 调用 `renderStencilPartMesh`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：`loadPolyMesh` 收集 ocular/ring/division 骨骼并调用 `setOcularSubtrees` / `setOcularRingSubtrees` / `setDivisionSubtrees`；`render` 中设置隐藏标志，第一人称 scope/sight 走 `renderPolyMeshThroughStencilHole`；`renderStencilPartMesh` 根据骨骼类型与变换类型发射网格并刷写缓冲。
- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`ocularBones` / `ocularRingBones` / `divisionBones` / `specialRootBones`、`set*Hidden`、`renderSubtreeForStencil`、`renderBonesForStencil`、`renderBonesStencilOnly`、`renderSubtreeInBoneSpace`、`computeSubtreeBoundsInBoneSpace`。
- `src/main/java/com/example/taczmeshloader/mixin/ScopeLensRendererMixin.java` 与 TaCZ 1.2 镜头相关逻辑见 F19。

## 当前状态

- 上游 0.3.0 已实现；依赖 TaCZ 的 `renderTempPart`、`BedrockAttachmentModel` 的ocular/division 路径字段及 TaCZ `RenderHelper.enableItemEntityStencilTest` / `disableItemEntityStencilTest`。
- `renderStencilPartMesh` 在第一人称外也会处理 ocular/division（取决于 TaCZ 的调用时机）；`ocular_ring` 仅第一人称模板路径处理。
- 与 AR 协调时的层级/延迟绘制逻辑见 F16，与 TSO 协调见 F17。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 已有完整瞄具模板渲染管线：`client/model/_AttachmentModelRender.java` 中 `renderBoth`、`renderScope`、`renderSight`、`renderOcularStencil`、`renderOcularAndDivision`、`renderDivisionOnly` 使用 `ClientRenderHelper.GL._stencilFunc/_stencilOp` 和 `GL_EQUAL` / `GL_GREATER` / `GL_INVERT` 完成模板写入、镜身裁剪与圆形目镜遮罩；`renderModelPart` 会临时设置 `part.visible = true` 并调用 `part.render` 或 `StaticBake.drawOrBakePatchable`。
- `AttachmentModelObject.resetCache()` 已识别 `scopeBodyPath`、`ocularRingPath`、`divisionOcularEntries`（`division` 节点通过 `renderer.setVisible(false)` 隐藏）；`_AttachmentModelRender` 在对应时机调用 `renderModelPart`。将 `poly_mesh` 作为 `IBedrockCube` 挂到这些骨骼后，CGC 的模板调用会自然包含网格几何；也可在 `renderModelPart` / `renderModelPart` 调用点增加独立网格发射。
- TML 的 `renderTempPart` 注入点没有同名类/方法对应物；CGC 对应入口是 `_AttachmentModelRender.renderModelPart` 及其上层 `renderBoth` / `renderScope` / `renderSight` / `renderOcularStencil` / `renderOcularAndDivision`；不需要复制 `BedrockAttachmentModelMixin`。
- 注意：TML 通过 `PolyMeshModel` 单独维护 ocular/ring/division 骨骼集合与隐藏标志，CGC 通过 `BedrockPart.visible` 和路径分类控制，二者需统一可见性，避免 `super_render` 重复绘制或模板写入缺失；CGC 使用独立模板缓冲源 `ClientRenderHelper.GL.getModelBufferSource()`（见其注释与 Iris 兼容处理），网格发射也必须使用同一缓冲/刷写语义，不能直接照搬 TaCZ 的 `OculusCompat.endBatch` 调用。模板相关 CGC 内部结构可能随版本变动，未做运行时验证。

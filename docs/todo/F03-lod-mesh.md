# F03 LOD 模型 mesh 支持

## 功能

- 枪械 LOD：`GunDisplayInstance.checkLod` 末尾读取 LOD 模型位置，按 `geo_models/<path>.json` 探测并加载 `TaczPolyMeshGunModel`；仅在 `hasMeshData()` 时替换 `lodModel` 左值，保留原 LOD 纹理。
- 配件 LOD：`ClientAttachmentIndex.checkLod` 末尾同样替换 `lodModel` 为 `TaczPolyMeshAttachmentModel`，同步 `isScope` / `isSight`，无网格或解析失败时保留 TaCZ 原模型和纹理。
- LOD 模型与普通模型共用同一 mesh 渲染、AR、VBO 与 Oculus 兼容路径。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/mixin/GunDisplayInstanceMixin.java`：`meshyloader$afterCheckLod` 读取 `GunLod.getModelLocation()`、探测 `geo_models/`、反射替换 `lodModel` 为 `Pair.of(polyLodModel, 原纹理)`。
- `src/main/java/com/example/taczmeshloader/mixin/ClientAttachmentIndexMixin.java`：`meshyloader$afterCheckLod` 读取 `AttachmentLod.getModelLocation()`，构造 `TaczPolyMeshAttachmentModel` 并替换 `lodModel`，保留原纹理。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：`setOverrideTexture` 预留了 LOD 固定纹理能力，但当前 `checkLod` 注入未调用它，而是保留原 Pair 右值。

## 当前状态

- 上游 0.3.0 已实现枪械与配件 LOD mesh；仅在探测到 `poly_mesh` 且模型确实含网格时替换。
- 上游 `TaczPolyMeshGunModel.setOverrideTexture` 当前无调用方；LOD 纹理实际由 `lodModel` 原有纹理提供。
- LOD 路径只对 TaCZ `GunDisplayInstance` / `ClientAttachmentIndex` 生效，不会修改没有 LOD 的模型。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC display 数据层已有 LOD：`GunDisplayTag.LOD_DISPLAY = "lod_display"`（旧键 `"lod"`），`GunDisplay.getLodDisplay()` 与 `AttachmentDisplay.getLodDisplay()` 返回 `_LodDisplay`，含 `model_location` / `texture_location`（`_AssetsDisplayTag.MODEL_LOCATION`、`TEXTURE_LOCATION`）。
- 枪械 LOD 在 `GunDisplayInstance.resetCache()` 中用同一 `gunModelType` 创建 `gunModelLod`，因此一旦 `mesh` 模型类型（F02）或 CGC 原生模型解析（F01）支持 `poly_mesh`，枪械 LOD 可自动复用；仍需在 auto-detect 路径下确认 LOD 模型也被探测/替换。
- 配件 LOD 在 `ClientAttachmentIndexInstance.resetCache()` 中通过 `AttachmentModelObject.fromPojo(bedrockModel)` 创建 `attachmentModelLod`，没有模型类型工厂；若仅通过 `IGunModelType` 接入，需要额外为配件 LOD 增加 hook（Mixin `ClientAttachmentIndexInstance` 或模型载入层统一处理）。
- CGC 渲染端已按 `ClientRenderDistance.shouldRenderLod` 切换模型与 LOD 纹理：`GunItemRenderer.renderByItem` 使用 `gunModelLod`，`AttachmentRender.renderAttachment` 与 `AttachmentItemRenderer._renderDefaultAttachment` 使用 `attachmentModelLod` 与 `_LodDisplay.texture_location`。因此接入重点是让 LOD 模型对象也携带 mesh 几何，不需要移植 TML 的反射替换逻辑。
- 注意：CGC 模型对象与 `_LodDisplay` 纹理由渲染端传入，不存在 TaCZ `lodModel` Pair 的纹理绑定方式；`setOverrideTexture` 这类 TaCZ 结构不需要照搬。

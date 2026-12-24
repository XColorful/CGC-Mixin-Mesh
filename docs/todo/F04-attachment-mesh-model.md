# F04 配件模型 mesh 接入

## 功能

- `ClientAttachmentIndex.checkTextureAndModel` 末尾按配件 display 的 `model` 位置读取 `geo_models/<path>.json`，探测到 `poly_mesh` 后构造 `TaczPolyMeshAttachmentModel` 并加载网格。
- 保留 cube-only 配件模型：解析后若 `hasMeshData()` 为 false，不替换 TaCZ 原模型，避免丢失 TaCZ 1.2 的镜头/瞄具数据。
- 有网格时同步 `isScope` / `isSight` 与 `setScopeLens(display.getScopeLens())`；配件模型既可在枪上渲染，也可作为独立物品在 GUI / 展示框 / 掉落物 / 第三人称渲染。
- 配件网格渲染区分普通路径与第一人称 scope/sight 模板路径，并通过 `MeshyBuffers` 刷写缓冲。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：继承 `BedrockAttachmentModel`；`loadPolyMesh(ResourceLocation)` 构建 `PolyMeshModel`；重写 9 参数 `render(...)`；处理纹理解析、visibility 恢复/恢复隐藏、模板孔绘制、缓冲刷写、VBO/AR/热成像判断。
- `src/main/java/com/example/taczmeshloader/mixin/ClientAttachmentIndexMixin.java`：`checkTextureAndModel` TAIL 探测、构造、加载与反射替换 `attachmentModel`；`checkLod` TAIL 处理 LOD（见 F03）。
- `src/main/java/com/example/taczmeshloader/tacz/GeoMeshProbe.java`：探测原始 JSON 是否包含 `"poly_mesh"`。
- 模板相关时机见 F05；TSO 相关见 F17；TaCZ 1.2 镜头锁定相关见 F19。

## 当前状态

- 上游 0.3.0 已实现；仅对探测到 `poly_mesh` 且实际解析出网格的配件替换模型。
- 配件纹理从 `TimelessAPI.getClientAttachmentIndex` 解析（独立渲染时扫描全部索引找到自身），渲染时传 `RenderType`；依赖 TaCZ `BedrockAttachmentModel` 的 `renderTempPart`、`ocularNodePaths`、`divisionNodePaths`、`scopeBodyPath` 等私有/保护结构。
- 当前上游 `ClientAttachmentIndexMixin` 通过反射写 `attachmentModel` / `lodModel` 私有字段；模型类构造与渲染签名均按 TaCZ 1.2.0 编写。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 配件索引在 `client/resource/instance/data/ClientAttachmentIndexInstance.java` 中创建普通与 LOD 模型，均调用 `AttachmentModelObject.fromPojo(bedrockModel)`；`AttachmentModelObject` 是 `final` 类，没有模型类型工厂，因此更适合在模型载入层统一支持 `poly_mesh`（F01），或通过 Mixin 在 `ClientAttachmentIndexInstance.resetCache()` / 模型创建后注入网格几何。
- CGC 已有配件瞄具/目镜结构：`AttachmentModelObject.resetCache()` 解析 `scopeBodyPath`、`ocularRingPath`、`divisionOcularEntries`（包括 `division` 隐藏标记），`_AttachmentModelRender.render` 在 `renderBoth` / `renderScope` / `renderSight` 中按模板测试绘制这些部件；`renderModelPart` 会临时将目标 `BedrockPart.visible` 设为 true 后调用 `part.render` / 静态烘焙。把网格作为 `IBedrockCube` 挂到对应 `BedrockPart` 后，普通与模板路径都可复用 CGC 的几何发射与烘焙。
- 配件纹理由 CGC 渲染端传入：`AttachmentRender.renderAttachment` 与 `AttachmentItemRenderer._renderDefaultAttachment` 根据 `AttachmentDisplay.texture_location` / `_LodDisplay.texture_location` 生成 `RenderType` 后调用 `attachmentModelObject.render(...)`，模型对象本身不需要 TML 的 `cachedTexture` 查找逻辑。
- CGC 的 `AttachmentDisplay` 有 `enableScope` / `enableSight` / `texture_location` / `lod_display`，`ClientAttachmentIndexInstance` 把 `_ScopeData` 中的 enable 标记同步到 `AttachmentModelObject.setEnableScope` / `setEnableSight`；不存在 TaCZ 1.2 `getScopeLens()` / `setScopeLens()` 字段（见 F19）。
- 注意：`AttachmentModelObject` 的 `super_render` 与 `_AttachmentModelRender.renderModelPart` 的调用关系、division 的隐藏逻辑与 TML 的 `restorePartVisibilityForPolyMesh` 不同，接入时需要按 CGC 现有可见性与模板路径验证是否存在重复绘制或隐藏部件漏绘。未做运行时验证。

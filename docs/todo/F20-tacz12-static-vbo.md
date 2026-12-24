# F20 TaCZ 1.2 外部静态 VBO / 展示柜 VBO 旁路

## 功能

- TaCZ 1.2.0 为第三人称持枪、地面掉落枪、展示框/展示柜/挂板上的枪新增外部静态 VBO 烘焙（配置 `EnableStaticItemGunVbo` / `EnableExperimentalDisplayGunVbo`，默认开启）；该外部模型只由 cube 构建，不含 `poly_mesh`，会导致纯 mesh 枪在这些场景消失。
- `MeshPresence.gunUsesMesh(ItemStack)` 检查枪本体及其 LOD、所有已装/内置配件的模型及 LOD 是否使用 TML mesh 模型；若是，两个 Mixin 分别让 TaCZ 的 `ExternalGunItemVboRenderer.tryRender` 返回 `StaticGunRenderResult.UNSUPPORTED`、`DisplayGunMeshGroup.tryRender` 返回 `false`，强制回退到常规 `BedrockGunModel.render` 路径，从而让 mesh 正常绘制。
- 仅对使用 mesh 的枪禁用 TaCZ 外部 VBO 优化，纯 cube 枪保持 TaCZ 的高速路径。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/MeshPresence.java`：`gunUsesMesh`、`isMeshGun`、`isMeshAttachment`，遍历枪械与附件类型及 LOD。
- `src/main/java/com/example/taczmeshloader/mixin/ExternalGunItemVboRendererMixin.java`：`@Inject(method = "tryRender", at = HEAD, cancellable = true, require = 0)`，命中时返回 `StaticGunRenderResult.UNSUPPORTED`。
- `src/main/java/com/example/taczmeshloader/mixin/DisplayGunMeshGroupMixin.java`：`@Inject(method = "tryRender", at = HEAD, cancellable = true, require = 0)`，命中时返回 `false`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`、`TaczPolyMeshAttachmentModel.java` 的 `hasMeshData()` 提供模型判定依据。

## 当前状态

- 上游 0.3.0 已实现；只针对 TaCZ 1.2.0 外部静态 VBO / 展示柜 VBO 两个缓存渲染器。
- Mixin 使用 `require = 0`，TaCZ 移除对应方法时只禁用该旁路，不崩溃。
- 该功能不是网格解析或渲染能力本身，而是为规避 TaCZ 1.2 新优化路径吞掉 mesh 而存在的版本适配。

## 能否接到 CGC

**结论：属于 TaCZ 1.2 专属优化旁路，不适用于 CGC（不适用）。**

依据：

- CGC 没有 `ExternalGunItemVboRenderer`、`DisplayGunMeshGroup`、`StaticGunRenderResult` 或 TaCZ 1.2 的 `EnableStaticItemGunVbo` / `EnableExperimentalDisplayGunVbo` 外部模型路径。CGC 的枪械物品渲染统一走 `GunItemRenderer` / `AnimateGeoItemRenderer` → `GunModelObject.render`（`client/renderer/item/GunItemRenderer.java`、`client/renderer/item/AnimateGeoItemRenderer.java`），第三人称、第一人称、掉落物、展示框等场景由 `ModelObject` / `StaticBake` 统一处理；不存在“外部 VBO 只烘焙 cube 而漏掉 mesh”的第二条路径。
- `MeshPresence` 的判定对象是 TaCZ `TimelessAPI` / `BedrockGunModel` / `BedrockAttachmentModel` / `AttachmentType`，CGC 对应对象为 `ClientResourceApi`、`GunModelObject`、`AttachmentModelObject`、`AttachmentCategory`，不能直接复用。CGC 的 `StaticBake` 在有 `poly_mesh` 支持（F01）后会烘焙完整模型几何，不需要额外旁路。
- 若未来 CGC 新增类似的外部静态 VBO 优化，应在那时按 CGC 架构重新评估；当前无对应实现，不迁移。

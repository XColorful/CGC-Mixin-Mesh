# F12 GUI / 界面渲染安全

## 功能

- `ScreenRenderTracker` 通过 Forge `ScreenEvent.Render.Pre` / `Post` 精确标记“当前正在执行 `Screen#render()`”的瞬间；枪械、配件、弹药、方块模型与 LRTactical 模型在此时禁用直接 VBO 与光源层开关，只走普通缓冲路径。
- 弹药/方块/LRTactical 还按 `ItemDisplayContext` 的 `GUI`、`HEAD`、`FIXED`、`NONE` 判定图标上下文并禁用 VBO；避免用 `Minecraft.screen != null` 判断导致菜单打开期间世界中的掉落物/展示框/其他玩家枪械也全部退化到昂贵路径。
- GUI / 物品栏预览使用普通顶点路径，避免某些情况下 VBO 直接绘制不显示或绘制错乱。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/render/ScreenRenderTracker.java`：`renderingScreen` 状态、`isRenderingScreen()`、Screen 事件回调。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：`isGuiLike = ScreenRenderTracker.isRenderingScreen()` 参与 `useVBO` 与 AR 判定。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：同样按 `isGuiLike` 禁用 VBO 并跳过光源层切换。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAmmoModel.java`、`TaczPolyMeshBlockModel.java`、`lrtactical/LrPolyMeshModel.java`：`isIconContext` + `isGuiLike`。
- `src/main/java/com/example/taczmeshloader/TacZMeshLoaderMod.java`：相关事件监听器注册。

## 当前状态

- 上游 0.3.0 已实现；`ScreenRenderTracker` 只在 Screen 渲染期间为 true，修复了 `screen != null` 造成的世界渲染性能退化。
- 该功能依附 TML 自己的直接 VBO 路径；TML 的模型渲染在 GUI 上下文仍会回退到普通 VertexConsumer。

## 能否接到 CGC

**结论：CGC 渲染架构已避免同类问题（已内置）。**

依据：

- CGC 的 GUI 物品渲染不走 3D 模型/VBO：`GunItemRenderer.renderByItem` 在 `transformType == GUI` 时使用 `GunDisplay.getSlotTextureLocation()`（缺失则 `ClientRenderUtils.getMissingTextureLocation()`）绘制槽位平面贴图；`AttachmentItemRenderer.renderByItem` 的 GUI 分支绘制 `SLOT_ATTACHMENT_MODEL` + `AttachmentDisplay.getSlotTextureLocation()`；`AmmoItemRenderer.renderByItem` 的 GUI 分支同样使用 `slotTextureLocation`；其余世界上下文才进入 `ModelObject.render`。
- CGC 的 `ModelObject` / `StaticBake` / `_AttachmentModelRender` 中没有使用 `Minecraft.getInstance().screen != null` 或 Screen 事件来关闭 VBO/烘焙的判断；世界渲染与 GUI 槽位渲染分离，不存在“菜单打开时世界模型全部退化”的 TML 旧问题。
- 若 Addon 后续增加自定义 GUI 内嵌 3D 模型预览（如玩家模型预览），应复用 CGC 的 `ModelObject` / 静态烘焙并为 GUI 场景避免直接 `VertexBuffer` 绘制；CGC 当前没有 `ScreenRenderTracker` 对应类，不需要为既有模型路径迁移。
- 注意：CGC 的 GUI 槽位渲染依赖 display 数据中的 `slot_texture_location`；`poly_mesh` 接入不影响该路径。未做运行时验证。

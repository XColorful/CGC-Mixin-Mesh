# F06 弹药模型 mesh 支持

## 功能

- 分别为弹药展示模型（`ammo`）、弹药实体模型（`ammo_entity`）与药壳模型（`shell`）加载 `poly_mesh`：按 display 中对应模型位置转换为 `geo_models/<path>.json` 探测并构建 `TaczPolyMeshAmmoModel`。
- 所有三类模型共用 `TaczPolyMeshAmmoModel`，保留原 `BedrockAmmoModel` 的 cube 渲染，再追加 mesh 层；mesh 按 cutout / translucent 分两次渲染。
- GUI / 图标类显示上下文（`GUI`、`HEAD`、`FIXED`、`NONE`）及正在渲染 Screen 时禁用直接 VBO 与光照层切换，避免 GUI 预览异常。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAmmoModel.java`：继承 `BedrockAmmoModel`；`loadPolyMesh(ResourceLocation modelLocation, ResourceLocation textureLocation)`；重写 10 参数 `render(...)`，先 `super.render`，再 `renderPolyMeshLayer`。
- `src/main/java/com/example/taczmeshloader/mixin/ClientAmmoIndexMixin.java`：在 `ClientAmmoIndex.checkTextureAndModel`、`checkAmmoEntity`、`checkShell` 的 TAIL 分别替换 `ammoModel`、`ammoEntityModel`、`shellModel` 字段。
- `src/main/java/com/example/taczmeshloader/render/ScreenRenderTracker.java`、`ShaderStateTracker.java`：分别用于 GUI 瞬间判定与光影切换缓存失效（见 F12、F11）。

## 当前状态

- 上游 0.3.0 已实现三类弹药模型；只探测并替换明确含 `poly_mesh` 的模型，普通 cube 模型保留 TaCZ 行为。
- `isIconContext` 判定除了 `ScreenRenderTracker` 外还按 `ItemDisplayContext` 禁用 VBO；`TaczPolyMeshAmmoModel` 的 mesh 渲染依赖传递给 `render` 的 `MultiBufferSource`（TaCZ 1.2 `BedrockAmmoModel` 10 参数版）。
- 三类模型共享同一个 `TaczPolyMeshAmmoModel` 实现；纹理由 display 传入，加载时与网格路径一起保存。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 的 `client/resource/instance/data/ClientAmmoIndexInstance.java` 已分别创建 `ammoModel`、`ammoEntityModel`、`ammoShellModel`，均通过 `AmmoModelObject.fromPojo(bedrockModel)`，模型位置来自 `AmmoDisplay` / `AmmoEntityDisplay` / `ShellDisplay`。`AmmoModelObject` 是 `final` 且无模型类型工厂，适合在模型载入层统一支持 `poly_mesh`（F01），或在 `ClientAmmoIndexInstance` 创建模型后注入网格几何。
- CGC 渲染消费者：`AmmoItemRenderer.renderByItem` 使用 `ammoModel`（GUI 直接绘制 slot 贴图，非 GUI 绘制模型）；`client/renderer/entity/GunProjectileRenderer.java` 使用 `getAmmoEntityModel()`；药壳由 `client/renderer/model/ShellRender.java` 使用 `getAmmoShellModel()`。三处都调用 `ModelObject.render` / `AnimatedModelObject` 体系，不依赖 TaCZ `BedrockAmmoModel` 的 10 参数 render 签名。
- CGC 的 `AmmoItemRenderer` 等已经处理 GUI slot 贴图与非法模型回退，模型对象本身无需实现 TML 的 `isIconContext` 禁用 VBO 逻辑；纹理由 `AmmoDisplay` / `AmmoEntityDisplay` / `ShellDisplay` 的 `texture_location` 交给渲染端创建 `RenderType`，而不是模型内部缓存纹理。
- 注意：CGC 当前无 `tacz.guns.client.model.BedrockAmmoModel`，不能直接复制 `TaczPolyMeshAmmoModel`；应把网格几何挂到 `AmmoModelObject` 的骨骼/`IBedrockCube` 上，或通过 Mixin 扩展模型载入流程。未做运行时验证。

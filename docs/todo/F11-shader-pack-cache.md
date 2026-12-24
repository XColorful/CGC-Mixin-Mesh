# F11 光影包 VBO 规避与切换缓存失效

## 功能

- 使用 Oculus 光影包时，`PolyMeshModel.shaderPackForbidsVbo()` 直接拒绝 VBO 路径，改走普通 VertexConsumer 路径，让 Iris 有机会补齐切线、`mc_midTexCoord`、`mc_Entity` 等额外顶点数据，避免使用切线的光影包下网格发白/法线方向错误。
- `ShaderStateTracker` 在每帧渲染 tick 开始时比较 Oculus 光影包启用状态；状态切换时清空所有已注册 `PolyMeshModel` 的 VBO 与 AR 网格缓存，避免残留旧法线/阴影状态导致阴影翻转。
- 模型加载完成后将 `PolyMeshModel` 注册到 tracker，资源关闭时注销；tracker 使用弱引用集合，兼容模型重新加载。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`shaderPackForbidsVbo()` 调用 `com.tacz.guns.compat.oculus.OculusCompat.isUsingRenderPack()`；`invalidateVboCache()` / `close()`。
- `src/main/java/com/example/taczmeshloader/render/ShaderStateTracker.java`：`OCULUS_LOADED`（`ModList.get().isLoaded("oculus")`）、弱引用 `registeredModels`、`register` / `unregister`、`onRenderTick` 比较 `OculusCompat.isUsingRenderPack()` 并调用 `invalidateVboCache()`。
- `src/main/java/com/example/taczmeshloader/render/MeshyBuffers.java` 与各模型中的 `OculusCompat.endBatch` 调用配合完成光影下的缓冲刷写。
- 注册入口：`src/main/java/com/example/taczmeshloader/TacZMeshLoaderMod.java` 注册 `ShaderStateTracker` 事件监听器。

## 当前状态

- 上游 0.3.0 已实现；依赖 TaCZ `OculusCompat` 与 Oculus 模组 ID 检测。
- 光影包判断只覆盖 Oculus（`oculus`）模组，不包含 Iris 独立加载器；TML 的 1.20.1 场景以 Oculus 为准。
- `PolyMeshModel.FORCE_CONSUMER_PATH = true` 当前已让 VBO 路径默认关闭，因此 `shaderPackForbidsVbo` 在当前构建中不会实际拦截到 VBO；但光影切换时仍会失效 AR 网格缓存。

## 能否接到 CGC

**结论：CGC 本体已内置等价处理（已内置）。**

依据：

- CGC 通过 `client/compat/iris/IrisCompat.java` 提供跨加载器判断：`isUsingRenderPack()`、`isRenderShadow()`、`endBatch(MultiBufferSource.BufferSource)` 等，底层由平台 Mixin/兼容层注入；应使用该封装，而非 TML/TaCZ 的 `com.tacz.guns.compat.oculus.OculusCompat`。
- CGC 静态烘焙已经把光影状态纳入缓存键与着色器选择：`StaticBakeCache.Key` 与 `PatchKey` 均包含 `shaderPack` 布尔字段；`StaticBake.available()` 在 `IrisCompat.isUsingRenderPack()` 为 true 或 CGC 烘焙着色器可用时启用；`StaticBake.resolveEntityShader()` 在光影包下返回 `RenderSystem.getShader()`，无光影时使用 CGC 自己的烘焙实体着色器；`BakedMesh` 记录 `extendedFormat`，`StaticBake` 在格式与当前光影状态不一致时退回即时路径，避免用错误顶点格式绘制。
- `StaticBakeCache.clearAll()` 在资源重载清理流程（`_AssetsInstanceManager.clear()`）中调用；因此 CGC 不需要单独的 `ShaderStateTracker` 监听光影切换来清理 VBO。若实现自定义非烘焙网格路径，需显式响应 `IrisCompat.isUsingRenderPack()` 变化或复用 `StaticBakeCache` 键。
- 注意：CGC 的烘焙路径要求 F01 先把 `poly_mesh` 纳入 `IBedrockCube`；在接入前该功能不会自动作用于网格。未做运行时验证。

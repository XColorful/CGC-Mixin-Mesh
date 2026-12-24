# F10 网格 VBO / 烘焙缓存与顶点发射

## 功能

- `PolyMesh` 为每个光照值缓存静态 VBO（`LinkedHashMap` LRU，最多 8 项），淘汰时关闭 VBO 并通知 `PolyMeshModel` 移除对应 `fullyUploadedLights` 记录；提供 `ensureUploaded`、`isVboReady`、`drawVBO`。
- `drawVBO` 在 1.20.1 下合成 `RenderSystem.getModelViewMatrix()` 与 PoseStack 矩阵后调用 `VertexBuffer.drawWithShader`，避免 YSM 等改变模型视图矩阵的场景错位。
- 无 VBO 时使用 CPU 顶点快速路径：预打包顶点数组 `packed()` + `emitFast` / `loadMatrices`，或逐项 `emitVertex`；另有面向 AR 的 `compileForAcceleratedMesh`（逐项写入以避免 AR 网格收集的顶点偏移/黑刺问题）与双面 `compileConsumerDoubleSided`。
- `PolyMeshModel` 通过 `fullyUploadedLights` 做 O(1) 就绪判断，避免每帧遍历全部骨骼；`allVboReady` / `ensureAllUploaded` 在 VBO 路径下批量上传。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/core/PolyMesh.java`：`vboCache`、`evictionListener`、`bakedX/Y/Z/NX/NY/NZ/U/V`、`ensureUploaded`、`drawVBO`、`invalidateVboCache`、`compileConsumer`、`compileForAcceleratedMesh`、`packed` / `loadMatrices` / `emitFast` / `emitVertex`、`expandBounds`。
- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`fullyUploadedLights`、`allVboReady`、`ensureAllUploaded`、`renderVBO`、`renderBonesVBO`、`FORCE_CONSUMER_PATH`（0.3.0 中为 `true`，临时强制关闭 VBO）。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：按 GUI / 热成像判断传入 `useVBO`。

## 当前状态

- 上游 0.3.0 已实现 VBO、光照 LRU 与 CPU 顶点快速路径；但 `PolyMeshModel.FORCE_CONSUMER_PATH = true` 使当前构建实际总是走 VertexConsumer / CPU 路径，VBO 代码保留但未启用。
- `PolyMesh` 的 VBO 缓存与 `PolyMeshModel` 的 `fullyUploadedLights` 通过淘汰监听器保持同步；`drawVBO` 的具体矩阵处理针对 1.20.1 及 YSM 兼容。
- 本功能是性能基础设施，不改变网格几何外观；AR 路径相关实现见 F16。

## 能否接到 CGC

**结论：CGC 本体已提供等价基础设施（已内置）。**

依据：

- CGC 已有完整的静态网格烘焙与缓存体系：`client/model/bake/StaticBake.java`（`drawOrBake`、`drawOrBakePatchable`、`drawMesh`、`available`、`resolveEntityShader`）、`client/model/bake/BakedMesh.java`（`bake` / `bakePatchable`、`updateLight` 原地改写 uv2 并重传原 VBO、`draw`、`extendedFormat`、`close`）、`client/model/bake/StaticBakeCache.java`（普通 `Key` 与不含光照的 `PatchKey`、按光照维护 variants、`clearAll`）。
- `ModelObject.render` 在非第一人称与第一人称分别走 `renderBaked` / `renderBakedFirstPerson`，烘焙时由 `BedrockPart.renderGeometry` / `bakeChunkGeometry` 调用每个 `IBedrockCube.compile` 发射顶点；`StaticBakeCache.PatchKey` 排除 light，`BakedMesh.updateLight` 做原地光照补丁，对应 TML 按光照维护 VBO 的需求。
- `BakedMesh.draw` 在 1.20.1 下显式用 `ClientRenderHelper.GL._getModelViewMatrix()` 与传入姿态合成 `modelView` 再 `drawWithShader`，已覆盖 TML `drawVBO` 的模型视图矩阵合成问题。
- `StaticBake.eligible()` 的注释说明 GUI 槽位不走模型渲染、不进入烘焙流程；`_AssetsInstanceManager.clear()` 调用 `StaticBakeCache.clearAll()` 清理重载缓存。因此接入 `poly_mesh` 时应把它作为 `IBedrockCube`（F01）纳入 CGC 烘焙，而不是移植 TML 的 `PolyMesh` VBO LRU 与 `FORCE_CONSUMER_PATH` 开关。
- 注意：CGC 烘焙目前只处理 `BedrockPart.cubes` 中的几何；在 F01 完成网格接入前，`poly_mesh` 不会自动进入此缓存。未做运行时验证。

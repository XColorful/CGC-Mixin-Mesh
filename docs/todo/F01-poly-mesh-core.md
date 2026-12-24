# F01 poly_mesh 核心解析与渲染

## 功能

- 解析基岩模型 JSON 中 `minecraft:geometry[0]` 的骨骼级 `poly_mesh`：`normalized_uvs`、`positions`、`normals`、`uvs`、`polys`，使用 `description.texture_width` / `texture_height` 归一化 UV。
- 顶点按骨骼 `pivot / 16` 转换到模型空间；X 不翻转、Y 翻转、V 翻转；三角形补一个重复末顶点组成退化四边形，多边形面不额外做通用三角剖分。
- 默认强制平面着色：用每个面首三个顶点求面法线，按多面体外向/内向多数决自动校正绕序，再按设置翻转法线。
- 按骨骼名称挂接网格，提供 `illuminated` 祖先传播、`translucent` 骨骼识别、子树排除、`ocular` / `ocular_ring` / `division` 隐藏组、子树渲染与包围范围计算等能力。
- 渲染入口支持 cutout / translucent 拆分、每光照 VBO 与 VertexConsumer 路径，以及可选的 AR 路径；`PolyFace` 是旧的逐面片辅助类。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：解析 `poly_mesh` 并建立 `meshMap`、祖先/发光/半透明骨骼表；实现 `renderWithTranslucentSplit`、`renderCutoutOnly`、`renderTranslucentOnly`、`renderSubtree*`、`renderSubtreeForStencil`、`renderSubtreeInBoneSpace`、`computeSubtreeBoundsInBoneSpace`、隐藏/排除组以及 `close()`。
- `src/main/java/com/example/taczmeshloader/core/PolyMesh.java`：单个骨骼网格的解析、平面法线、UV、VBO 缓存（每光照 LRU，上限 8）与顶点发射（`compileConsumer`、`compileForAcceleratedMesh` 等）。
- `src/main/java/com/example/taczmeshloader/api/IPolyMeshBone.java`：骨骼抽象接口（名称、pivot、旋转、缩放、可见性、发光、子骨骼、`applyTransform`）。
- `src/main/java/com/example/taczmeshloader/core/PolyFace.java`：旧版逐面辅助类，当前 `PolyMesh` 渲染路径未使用。

## 当前状态

- 上游 0.3.0 已实现并用于枪械、配件、弹药等模型；`PolyMeshModel.FORCE_CONSUMER_PATH` 在 0.3.0 中为 `true`，会强制关闭 VBO 路径。
- 网格面向三角形/四边形（三角形以退化 quad 适配 QUADS 模式）；没有对任意凸/凹多边形做通用三角化。
- `PolyMesh` 内含直接构造 `BufferBuilder`、`VertexBuffer` 与 OpenGL 矩阵操作的平台代码；`PolyFace` 当前无引用。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 模型解析只有方块几何：`core/src/main/java/dev/xcolorful/customgun/client/resource/assets/model/BedrockModel.java`、`.../bedrock/geometry/_Bone.java`、`.../bedrock/geometry/bone/_Cube.java` 没有 `poly_mesh` 字段；`_Bone.fromJsonReader` 遇到未知键会走 `ResourcePojo.readCustomKey`（`reader.skipValue()`）静默跳过。`_ModelLoader.loadNewModel` 只根据 `_Bone.getCubes()` 构造 `BedrockCubeBox` / `BedrockCubePerFace`，`loadLegacyModel` 为空。因此当前 CGC 会直接忽略 `poly_mesh` 数据。
- CGC 已经扫描 `geo_models` 老资源目录：`AssetsFolderName.MODEL_OLD1 = "geo_models"`，`client/resource/assets/ModelManager.java` 同时扫描 `cgc_models` / `geo_models`，TML 的 `geo_models/<path>.json` 路径约定无需另建资源目录。
- CGC 有可复用的几何编译扩展点：`client/model/bedrock/BedrockPart.java` 的 `cubes` 是 `ObjectList<IBedrockCube>`，`compile()` 会对每个 `IBedrockCube` 调用 `IBedrockCubeCompile.compile(PoseStack.Pose, VertexConsumer, int light, int overlay, float r, float g, float b, float a)`；`renderGeometry` / `bakeChunkGeometry` / `bakeSubtreeGeometry` 都走此路径。把 `poly_mesh` 解析为自定义 `IBedrockCube`（或扩展 `_Bone` / `_ModelLoader`）后，`ModelObject` 的骨骼变换、可见性、静态烘焙和 `_AttachmentModelRender.renderModelPart` 都能直接消费网格。
- 若选择独立于 `BedrockPart` 的渲染层，也可复用 `PolyMeshModel` 思路，但需要同时处理 CGC 的动画、`StaticBake` 与模板渲染时序；优先考虑挂到 `BedrockPart` 的 cube 列表。
- 风险点：TML 的平面法线/绕序约定、UV 翻转与透明骨骼识别需按 CGC 现有实体顶点格式验证；`_Bone` POJO 缓存与原始 JSON 解析路径需避免重复读盘。未做运行时验证。

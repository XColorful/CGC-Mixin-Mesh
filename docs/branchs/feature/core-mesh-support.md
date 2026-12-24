# 分支处理记录：feature/core-mesh-support

> 本文件保存 `feature/core-mesh-support` 分支的处理记录、待测试项、测试状态与 PR 进度。
> 后续测试与 PR 进展请直接更新本文件，不要只留在对话记录中。
> 游戏内测试主清单见根目录 [TESTING.md](../../TESTING.md)（可直接勾选）；本文件的测试项为分支备份记录。
> Wiki 位于 `docs/wiki/` 并已同步到本地 `../CGC-Mixin-Mesh.wiki/`（CC-BY-SA-4.0）。

## 基本信息

- 分支：`feature/core-mesh-support`
- 基线：`core1.20.1`（`e0522a0 docs: clarify agent commit rule in ai-generation skill`）；CGC 基线 `core1.20.1`（`f0991ebbb wiki: Remove unrelated events from timeline`）；上游参考 TacZ Mesh Loader `1.20.1`（`02f6997 Update 0.3.0`）
- 范围：TODO F01（poly_mesh 核心解析与渲染）、F02（枪械模型 mesh 接入）
- 提交数：2 个功能 commit + 1 个文档 commit
- 编译验证：
  - 命令：`JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
  - 结果：`BUILD SUCCESSFUL`，无编译错误与警告（`:core:compileJava`、`:forge-compat:compileJava`、`:forge-compat:reobfJar` 均执行；Mixin annotation processor 生成空 refmap，符合目标均为 CGC 类且 `remap = false`）
- 运行时验证：**未执行**。未启动游戏 / 专用服务端，未做日志检查与游戏内测试；所有手动项见 `TESTING.md`，均未勾选。
- 新增 AI 标记：F01 `@PureAiGenerated` 55 处 / `@NeedHumanReview` 55 处；F02 `@PureAiGenerated` 20 处 / `@NeedHumanReview` 20 处；合计 75 / 75（统计范围 `e0522a0..104cc76`，仅统计新增代码行，不包含对已有入口方法的最小修补）
- 平台 API 使用：新增 `FMLClientSetupEvent` 注册（`forgeclient/CgcmMeshForgeClient`）用于在 CGC 资源加载前注册模型类型；`FMLJavaModLoadingContext` 改为构造参数注入（与 CGC-Mixin-Addon 一致）；模型资源读取使用原版 `Minecraft#getResourceManager`、`ResourceLocation` 创建复用 CGC `IMcRegistry#createResourceLocation`
- 推送状态：已推送 `origin/feature/core-mesh-support`；PR https://github.com/XColorful/CGC-Mixin-Mesh/pull/1（待审查）

## 提交记录

| 顺序 | commit | 编号 | 功能 | 主要新增/修改 |
| --- | --- | --- | --- | --- |
| 1 | `c5ff3b6` | F01 | poly_mesh 核心解析与渲染 | `client/model/mesh/PolyMesh`、`PolyMeshModel` |
| 2 | `104cc76` | F02 | 枪械模型 mesh 接入 | `MeshGunModelObject`、`MeshGunModelType`、`GeoMeshResource`、`GunDisplayInstanceMixin`；`CgcmMeshClient` / `CgcmMeshForgeClient` / `CgcmMeshForge` 初始化与 `cgcmmeshclient.mixins.json` 更新 |
| 3 | 文档 commit | - | 文档与测试清单 | `TODO.md`、`TESTING.md`、`docs/branchs/feature/core-mesh-support.md`、`docs/wiki/` 同步 `.wiki` |

## 实现说明

### F01（`c5ff3b6`）

- `PolyMesh implements IBedrockCube`：直接加入 CGC `BedrockPart.cubes`，由 `BedrockPart.compile` / `renderGeometry` / `bakeChunkGeometry` / `StaticBake` 统一编译，不建立并行渲染器。
  - 解析 `minecraft:geometry[0]` 下每个骨骼的 `poly_mesh`：`normalized_uvs`、`positions`、`normals`、`uvs`、`polys`，使用 `description.texture_width` / `texture_height` 归一化 UV。
  - 顶点按骨骼绝对 `pivot` 转换到 CGC 方块局部空间：`(x - pivotX) / 16`、`(pivotY - y) / 16`、`(z - pivotZ) / 16`（X 不翻转、Y 翻转、Z 不翻转），UV 的 V 翻转。
  - 强制平面法线：按每个面首三个顶点计算法线；先按面质心相对网格中心的外向/内向多数决（阈值 `inward > outward * 1.5`）决定是否整体反转顶点绕序，再计算最终法线，保证 CGC 面剔除与光照方向一致。
  - 三角形补一个重复末顶点组成退化四边形（4 顶点），多边形不做通用三角剖分。
  - `compile` 写入前检查隐藏组 / 排除状态；另提供 `compileAlways`、`compileDoubleSided` 与 `expandBounds`。
- `PolyMeshModel`：解析原始 JSON，`attach(Collection<BedrockPart>)` 挂接网格并建立索引。
  - 发光祖先传播：结合 `BedrockPart.illuminated` 与 `_illuminated` 后缀沿骨骼树传播，记录带网格的发光骨骼；CGC 正常渲染路径本身也沿树传递满亮光照。
  - 半透明骨骼识别：骨骼名（小写）包含 `translucent` 时标记其 `PolyMesh` 与集合。
  - 子树排除：`setExcludeSubtree` / `addExcludeSubtree` / `clearExcludeSubtree`。
  - 隐藏组：自动识别并按骨骼树收集 `ocular` / `ocular_sight` / `ocular_scope`（含数字后缀）、`ocular_ring`、`division`（含数字后缀）；提供 `setOcularSubtrees` / `setOcularRingSubtrees` / `setDivisionSubtrees` 与 `setOcularBonesHidden` / `setOcularRingBonesHidden`；division 始终从正常渲染路径排除。
  - 子树渲染与范围：`renderSubtreeDirect`、`renderSubtreeForStencil`（跳过嵌套特殊组根）、`renderSubtreeInBoneSpace`（双面）、`computeSubtreeBoundsInBoneSpace`（像素单位）、`hasMeshInSubtree`。
  - 与 cube 共存：只向 `BedrockPart.cubes` 追加网格，不删除或修改原方块几何。

### F02（`104cc76`）

- `MeshGunModelType implements IGunModelType`：类型名 `mesh`，在 `FMLClientSetupEvent`（`CgcmMeshClient#onClientSetup`）调用 `GunModelType.registerGunModelType` 注册，确保 resource reload 解析 display JSON 前可用。
- `MeshGunModelObject extends GunModelObject`：在 `resetCache()` 中先执行 `super.resetCache()` 保留 CGC 动画、配件、定位组、弹匣、功能渲染器流程，再定位原始模型 JSON 并解析 / 挂接 `poly_mesh`；失败时记录错误并保留 cube 几何。
- `GeoMeshResource`：按 CGC 扫描顺序（`geo_models` 覆盖 `cgc_models`）优先读取 `geo_models/<path>.json`，不存在时读取 `cgc_models/<path>.json`；提供 `containsPolyMesh` 字符串快速探测、`loadRaw` 原始 JSON 读取、`findModelLocation(BedrockModel)` 实例反查位置。
- `GunDisplayInstanceMixin`（`forgeclient.mixin`，`remap = false`）：在 `GunDisplayInstance.resetCache` 对 `gunModel` 字段 `PUTFIELD` 之后注入：
  - 仅当 display 未显式指定类型或显式指定 `default`，且当前模型为默认 `GunModelObject.class` 精确类型时考虑替换；
  - 模型原始 JSON 含 `poly_mesh` 且 `MeshGunModelObject` 成功挂接网格（`hasMeshData()`）时才替换字段；
  - 其他 addon 注册的自定义模型类型、LOD 模型（F03）、无网格或解析失败时保持原模型。
- `CgcmMeshForge` 构造函数改为注入 `FMLJavaModLoadingContext`，由 `CgcmMeshForgeClient.init(context)` 向 mod event bus 注册 `FMLClientSetupEvent` 监听；`cgcmmeshclient.mixins.json` 的 `package` 更新为 `dev.xcolorful.cgcmixin.mesh.forgeclient.mixin` 并登记 `GunDisplayInstanceMixin`。

## 文件清单

新增：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMesh.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMeshModel.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshGunModelObject.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshGunModelType.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/resource/mesh/GeoMeshResource.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/GunDisplayInstanceMixin.java`

修改：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/CgcmMeshClient.java`（新增 `onClientSetup`）
- `core/src/main/resources/cgcmmeshclient.mixins.json`（客户端 Mixin 包与条目）
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forge/CgcmMeshForge.java`（构造注入 `FMLJavaModLoadingContext`）
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/CgcmMeshForgeClient.java`（注册 `FMLClientSetupEvent`）

## 已知限制与后续项

- **半透明分层未实现（F09）**：骨骼名含 `translucent` 的网格已识别并暴露给 `PolyMeshModel`，但尚未拆分 `RenderType.entityTranslucentCull` 缓冲与批量刷写，当前随正常管线（`entityCutout`）绘制，alpha < 0.5 的像素可能被裁掉。
- **瞄具模板未接入（F05）**：`ocular` / `ocular_ring` / `division` 隐藏组与 `renderSubtreeForStencil` / `renderSubtreeInBoneSpace` / `computeSubtreeBoundsInBoneSpace` 已在核心层实现，但 CGC 配件 `AttachmentModelObject` / `_AttachmentModelRender` 尚未调用这些接口，attachments 也未加载 mesh（F04）。
- **动态隐藏 / 排除与静态烘焙缓存**：`ocularBonesHidden`、`ocularRingBonesHidden`、`excludeSubtree` 等运行时状态变化未进入 CGC `BedrockPart.stateHash()` / 静态烘焙指纹；当前主要用于加载期或后续 F05 / F08 的原生渲染路径接入，接入动态开关时需要配合烘焙失效处理。
- **LOD 未接入（F03）**：自动探测只替换主模型；`gunModelLod` 默认仍为 `GunModelObject`（显式 `mesh` 类型时 LOD 也会经 `MeshGunModelType` 创建 `MeshGunModelObject`，但 LOD 原始 JSON / 纹理逻辑待 F03 验证）。
- **其他模型类型未接入**：配件（F04）、弹药（F06）、方块（F07 阻塞）尚未加载/渲染 `poly_mesh`；附加弹匣（F08）尚未针对 mesh 子树调用 `renderSubtreeDirect`。
- **多边形三角剖分**：仅按上游约定为三角形补退化四边形；超过 4 顶点的多边形不做通用三角剖分。
- **未做运行时验证**：Mixin 注入字段目标、渲染方向、UV、光照与烘焙行为需按 `TESTING.md` 在游戏中确认。

## 测试状态

- 未执行任何游戏内 / 服务端运行时测试。
- 待测试项见根目录 [TESTING.md](../../TESTING.md) 的「当前测试」F01 / F02 部分，全部为 `- [ ]`。
- 已测试通过项：无（待用户测试后回填并归档到本节）。

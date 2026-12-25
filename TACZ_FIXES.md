# TaCZ 问题修复与开关补齐清单

> 用途：供 CGC 统一集中修复/查看上游 TaCZ 缺陷与缺失开关。仅收录「修复 TaCZ 问题」与「为 TaCZ 无法禁用/缺少开关的行为添加开关」两类功能；全新功能不在本清单内。
> 口径补充：原本 TaCZ 未内置的渲染性能修复/优化（如持久 VBO、光影 VBO 规避、GUI 渲染安全）同样按「修复 TaCZ 问题」列入第一节；无论 CGC 已内置、已实现还是阻塞/不适用，均列出并注明本仓库与 CGC 当前状态。上游参考为 TacZ Mesh Loader 0.3.0（下称 TML）。

## 一、修复 TaCZ 问题 / Bug

### 1. 网格持久 VBO / 烘焙缓存与顶点发射（F10）
- **配置项 / 触发方式**：无配置项；`poly_mesh` 渲染路径自动生效。
- **TaCZ 问题**：TaCZ/TML 早期渲染路径没有网格持久 VBO 与按光照烘焙缓存，每帧重复在 CPU 组装网格顶点，绘制开销大；光照变化或模型重复渲染时缺少缓存复用。上游 TML 以按光照 LRU 的静态 VBO、`fullyUploadedLights` 快速就绪判断和 CPU 快速顶点路径修复该性能问题。
- **实现方式**：本仓库相关 Mixin 0 个（未单独实现持久 VBO/烘焙缓存；`PolyMesh implements IBedrockCube` 接入 CGC 静态烘焙体系）。CGC API：`IBedrockCube`、`StaticBake`、`BakedMesh`、`StaticBakeCache`（CGC 已按光照烘焙并缓存，`BakedMesh.updateLight` 原地更新光照）。上游 TML 相关 Mixin 0 个（`core/PolyMesh.java`、`core/PolyMeshModel.java`、`tacz/TaczPolyMeshGunModel.java` 中的 VBO 缓存/顶点发射路径）。
- **本仓库实现状态**：未单独实现（由 CGC 已内置能力承担；本模组网格已作为 `IBedrockCube` 进入 CGC 静态烘焙）。
- **CGC 当前状态**：已内置（`StaticBake` / `BakedMesh` / `StaticBakeCache`）。

### 2. 光影包 VBO 规避与切换缓存失效（F11）
- **配置项 / 触发方式**：无配置项；检测到光影包启用/切换时自动生效。
- **TaCZ 问题**：使用 Oculus/Iris 光影包时直接绘制 VBO 会让 Iris 无法补齐切线、`mc_midTexCoord`、`mc_Entity` 等额外顶点数据，网格发白/法线方向错误；切换光影时旧的 VBO/AR 网格缓存未失效会残留错误法线与阴影状态。上游 TML 在光影下拒绝 VBO、并在光影状态切换时清空网格缓存。
- **实现方式**：本仓库相关 Mixin 0 个（未单独实现；F09/F13 仅复用 CGC 的 `IrisCompat` 判定与刷写）。CGC API：`IrisCompat.isUsingRenderPack()`、`IrisCompat.isRenderShadow()`、`IrisCompat.endBatch(...)`；`StaticBakeCache` 缓存键包含 `shaderPack` 字段，`StaticBake.available()` / `resolveEntityShader()` 按光影状态选择路径，`_AssetsInstanceManager.clear()` 调用 `StaticBakeCache.clearAll()` 清理。上游 TML 相关 Mixin 0 个（`render/ShaderStateTracker.java` 监听渲染 tick、`core/PolyMeshModel.java`、`render/MeshyBuffers.java`）。
- **本仓库实现状态**：未单独实现（CGC 已内置等价处理）。
- **CGC 当前状态**：已内置（`IrisCompat` + 含光影维度的 `StaticBakeCache`）。

### 3. GUI / 界面渲染安全（F12）
- **配置项 / 触发方式**：无配置项；GUI/屏幕渲染上下文自动生效。
- **TaCZ 问题**：TML 模型渲染路径曾用 `Minecraft.screen != null` 判断 GUI 上下文，导致菜单打开期间世界中的掉落物、展示框、其他玩家枪械全部退化到昂贵渲染路径（世界渲染性能退化）；GUI / 物品栏预览中直接 VBO 绘制也可能不显示或错乱。上游 TML 以精确的 `ScreenRenderTracker`（ScreenEvent）和图标上下文判断替代。
- **实现方式**：本仓库相关 Mixin 0 个（未实现 `ScreenRenderTracker`）。CGC 内置路径：GUI 物品渲染直接绘制 slot 贴图（`GunItemRenderer` / `AttachmentItemRenderer` / `AmmoItemRenderer` 的 GUI 分支），世界渲染与 GUI 槽位渲染分离，`ModelObject` / `StaticBake` / `_AttachmentModelRender` 不使用 `screen != null` 开关，不需要 `ScreenRenderTracker`。上游 TML 相关 Mixin 0 个（`render/ScreenRenderTracker.java` 监听 ScreenEvent，各 `TaczPolyMesh*Model` 按 `isGuiLike` / `isIconContext` 禁用 VBO）。
- **本仓库实现状态**：未实现（CGC 已内置等价行为）。
- **CGC 当前状态**：已内置（GUI slot 贴图路径与 3D 模型路径分离，无屏幕判断性能退化）。

### 4. Accelerated Rendering (AR) 兼容（F16）
- **配置项 / 触发方式**：上游配置 `accelerated_rendering.arMode` / `arModeWithShaders` / `arForScopes`（本仓库未注册这些配置项）；安装并启用 Accelerated Rendering 时触发。
- **TaCZ 问题**：TaCZ 的 AR 路径只处理 cube；`poly_mesh` 未接入 AR 网格缓存与渲染层级时，AR 开启后网格缺失或层级错误，第一人称瞄具模板下还会在镜内映出枪体，且无法享受 AR 的网格缓存/合批性能收益。上游 TML 把 mesh 纳入 AR 缓存，并放到与 cube 相同的层级（枪 `-940`、第一人称镜身 `-942`），同时用模板前后回调避免镜内映出枪体。
- **实现方式**：本仓库相关 Mixin 0 个（阻塞、未实现）。CGC API：无可用 AR API（CGC `client/compat/ar/ARCompat.java` 仅为空注入点，`GunModelAR` / `AttachmentModelAR.renderBoth/renderScope/renderSight` 均返回 `false`，无 AR 依赖与网格缓存/层级接口）。上游 TML 相关 Mixin 0 个（`compat/ar/ARCompat.java`、`ARCompatImpl.java`、`PolyMeshAcceleratedRenderer.java`，`core/PolyMesh.java` 的 `renderAccelerated` / `compileForAcceleratedMesh`，`tacz/TaczPolyMeshGunModel.java`、`TaczPolyMeshAttachmentModel.java`、`TaczMeshyIntegration.java`，直接调用 AR 扩展 API 与 TaCZ `ARCompat`）。
- **本仓库实现状态**：未实现（阻塞）。
- **CGC 当前状态**：阻塞（CGC 无 AR 实现/API，AR 兼容为空壳，`arMode` 等配置不注册）。

### 5. TaCZ: Scope Overhaul (TSO) 兼容（F17）
- **配置项 / 触发方式**：无配置项；检测到 `taczso` 模组时自动启用（上游 `ModList.isLoaded("taczso")`）。
- **TaCZ 问题**：安装 TSO 时 mesh 瞄具出现三类渲染缺陷：① `PipLensRenderer.makeDeferredMeshWriter` 只重放 cube，光影延迟绘制期间 mesh 的 ocular/division 缺失；② mesh 枪重画瞄具时 TaCZ `BedrockGunModel.render` 末尾提前禁用/清空模板，导致整个瞄具重复绘制、TSO 镜头效果叠加与瞄具晃动；③ TSO `computeOcularGeometry` 只按 ocular 下 cube 范围计算镜头形状，旋转过的 mesh ocular 几何/覆盖范围错误。上游 TML 通过包装延迟写入 Runnable、保留模板缓冲、修正 ocular 几何并补充不可见包围 cube 修复。
- **实现方式**：本仓库相关 Mixin 0 个（阻塞、未实现）。CGC API：无对应 TSO/模板保留钩子（CGC 模板保留与清理由自身 `_GunModelRender` / `_AttachmentModelRender` 控制，与 TaCZ 清理位置不同，无法直接套用）。上游 TML 相关 Mixin 2 个（`mixin/tso/BedrockGunModelStencilMixin.java`、`mixin/tso/TsoPipLensRendererMixin.java`，后者 `@Pseudo`、`require = 0`）；另 `compat/tso/TsoCompat.java`、`TsoMeshBoundsCube.java` 与 `tacz/TaczPolyMeshAttachmentModel.java`、`TaczPolyMeshGunModel.java` 辅助。
- **本仓库实现状态**：未实现（阻塞）。
- **CGC 当前状态**：阻塞（CGC 无 TSO 兼容，需 TSO 先支持 CGC 或在 CGC 中另建兼容层）。

### 6. TaCZ 1.2 镜头 / 热成像 / 渲染接口适配（F19）
- **配置项 / 触发方式**：无配置项；TaCZ 1.2.0 环境自动生效。
- **TaCZ 问题**：TaCZ 1.2.0 新增瞄具镜头效果（畸变/色差/暗角/夜视/热成像）、热成像缓冲 `ScopeThermalRenderer.ThermalBuffers`、`ScopeLensRenderer` 捕获与瞄具 `render` 新签名；TML 接入 mesh 时出现热成像图像缺少 mesh 枪/配件（VBO 绕过缓冲包装）、重画瞄具时 `ScopeLensRenderer.capture` 把镜头效果记录两次、镜头范围未包含 mesh ocular 顶点，以及 cube-only 配件重建模型导致暗视/热成像失效等渲染缺陷。
- **实现方式**：本仓库相关 Mixin 0 个（不适用、未实现）。CGC API：无对应系统（CGC 无 `ScopeLensRenderer`、`ScopeThermalRenderer` / `ThermalBuffers`、`AttachmentDisplay.scopeLens`，也无 TaCZ 1.2 的 `render` 签名与 `MultiBufferSource` 传递；CGC 瞄具遮罩由 `_AttachmentModelRender.renderOcularAndDivision` 的 `GL_INVERT` 圆形遮罩实现）。上游 TML 相关 Mixin 3 个（`mixin/ScopeLensRendererMixin.java`、`mixin/BedrockAttachmentModelMixin.java`、`mixin/ClientAttachmentIndexMixin.java`；其中 `BedrockAttachmentModelMixin` 与 F05 共享）；另 `tacz/TaczPolyMeshGunModel.java`、`TaczPolyMeshAttachmentModel.java`、`TaczPolyMeshAmmoModel.java`、`TaczPolyMeshBlockModel.java`、`render/MeshyBuffers.java`。
- **本仓库实现状态**：未实现（不适用，属于 TaCZ 1.2 专属适配）。
- **CGC 当前状态**：不适用（CGC 渲染签名、缓冲策略与瞄具镜头实现与 TaCZ 1.2 不同，无对应目标）。

### 7. TaCZ 1.2 外部静态 VBO / 展示柜 VBO 旁路（F20）
- **配置项 / 触发方式**：无配置项；自动对使用 `poly_mesh` 的枪械/配件生效；TaCZ 侧配置 `EnableStaticItemGunVbo` / `EnableExperimentalDisplayGunVbo` 默认开启时触发。
- **TaCZ 问题**：TaCZ 1.2.0 为第三人称持枪、地面掉落枪、展示框/展示柜/挂板新增外部静态 VBO 烘焙，该外部模型只由 cube 构建、不含 `poly_mesh`，导致纯 mesh 枪在这些场景整枪消失。上游 TML 对 mesh 枪让 `ExternalGunItemVboRenderer.tryRender` 返回 `StaticGunRenderResult.UNSUPPORTED`、`DisplayGunMeshGroup.tryRender` 返回 `false`，强制回退常规模型渲染；纯 cube 枪保留 TaCZ 高速路径。
- **实现方式**：本仓库相关 Mixin 0 个（不适用、未实现）。CGC API/内置：CGC 无 `ExternalGunItemVboRenderer` / `DisplayGunMeshGroup` / `StaticGunRenderResult` 或 TaCZ 1.2 外部 VBO 配置；物品渲染统一走 `GunItemRenderer` / `AnimateGeoItemRenderer` → `GunModelObject.render` / `ModelObject.render`，CGC `StaticBake` 烘焙完整含 mesh 模型，不存在只烘焙 cube 的第二条 VBO 路径，无需旁路。上游 TML 相关 Mixin 2 个（`mixin/ExternalGunItemVboRendererMixin.java`、`mixin/DisplayGunMeshGroupMixin.java`，均 HEAD 注入且 `require = 0`）；另 `tacz/MeshPresence.java` 做 mesh 枪判定。
- **本仓库实现状态**：未实现（不适用，CGC 无对应优化路径）。
- **CGC 当前状态**：不适用 / 已规避（CGC 统一静态烘焙包含 mesh 的完整模型）。

### 8. ModernFix late mixin 预加载（F21）
- **配置项 / 触发方式**：无配置项；客户端启动初始化（`FMLClientSetupEvent` 的 `enqueueWork`）自动执行。
- **TaCZ 问题**：ModernFix 的 `mixin.perf.clear_mixin_classinfo` 在标题画面后于后台线程强制加载尚未加载的 Mixin 目标类（TaCZ `com.tacz.guns.client.model.BedrockAttachmentModel`），与 TML 的 Mixin 应用产生类加载竞态，导致崩溃或冻结。上游 TML 在客户端初始化主动 `Class.forName` 预加载目标类（失败仅 warn）以规避该问题。
- **实现方式**：本仓库相关 Mixin 0 个（不适用、未实现）。CGC API：无预加载逻辑；CGC 配件模型类为 `AttachmentModelObject` / `_AttachmentModelRender`，加载时机与 TaCZ 不同，当前未发现需预加载的 Mixin 目标，也未做 ModernFix 实机验证。上游 TML 相关 Mixin 0 个（预加载本身由 `tacz/TaczMeshyIntegration.java#preloadLateMixinTargets` 的普通 `Class.forName` 实现；被预加载的 `BedrockAttachmentModel` 是上游 `mixin/BedrockAttachmentModelMixin.java` 的目标，与 F05/F19 共享）。
- **本仓库实现状态**：未实现（不适用，无对应预加载目标）。
- **CGC 当前状态**：不适用 / 未实现（CGC 无 TaCZ 目标类与已知 ModernFix 竞态）。

## 二、为 TaCZ 无法禁用 / 缺少开关的行为添加开关

### 1. 光影阴影 pass 跳过 mesh 开关（F13）
- **配置项 / 触发方式**：客户端配置 `config/cgcmmesh-client.toml` 的 `shaders.renderMeshShadows`（默认 `false`，保存后热重载）；为 `false` 且处于光影阴影 pass（`IrisCompat.isUsingRenderPack() && IrisCompat.isRenderShadow()`）时跳过 `poly_mesh` 发射，cube 部分仍正常投射阴影。
- **TaCZ 缺失开关**：光影包启用时 `poly_mesh` 进入阴影绘制 pass 开销大（注释提示 shaders 下 mesh 枪较重），TaCZ/TML 缺少只关闭网格阴影、保留 cube 阴影的开关（上游 TML 以同一配置项提供；CGC 本体原先没有网格阴影配置）。
- **实现方式**：本仓库相关 Mixin 1 个：`core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/mixin/StaticBakeMixin.java`（`StaticBake.eligible` 返回时命中 `MeshClientConfig.skipMeshInThisShadowPass()` 则改为 `false`，使阴影 pass 关闭静态烘焙、整模退回即时路径；该类同时承担 F14 渲染统计的 `drawMesh` 注入，共享计数，不重复计入本项）。非 Mixin 部分：`PolyMesh.emit` 开头早退、`MeshClientConfig.skipMeshInThisShadowPass()`。CGC API：`IModConfigSpecBuilder` / `IModConfigSpec` / `ModConfigType.CLIENT` 注册客户端配置（`MeshClientConfig`），`IrisCompat.isUsingRenderPack()` / `isRenderShadow()` 判定光影与阴影 pass。上游 TML 相关 Mixin 0 个（`config/TmlClientConfig.java` + `core/PolyMeshModel.java` 早退，`render/RenderStats.pass()` 调用 `OculusCompat.isRenderShadow()`）。
- **本仓库实现状态**：已实现（F13，提交 `e23e47d`）。
- **CGC 当前状态**：已实现（由本模组提供；CGC 本体无 `renderMeshShadows` 配置，且 CGC 静态烘焙把 cube 与 mesh 烘入同一 VBO，关闭时阴影 pass 整模退回即时渲染；开启光影且未装光影兼容组件时按非阴影 pass 处理）。

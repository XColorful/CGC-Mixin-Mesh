# 分支处理记录：feature/scope-and-ammo-mesh

> 本文件保存 `feature/scope-and-ammo-mesh` 分支的处理记录、待测试项、测试状态与 PR 进度。
> 后续测试与 PR 进展请直接更新本文件，不要只留在对话记录中。
> 游戏内测试主清单见根目录 [TESTING.md](../../TESTING.md)（可直接勾选）；本文件的测试项为分支备份记录。
> Wiki 位于 `docs/wiki/` 并已同步到本地 `../CGC-Mixin-Mesh.wiki/`（CC-BY-SA-4.0）。

## 基本信息

- 分支：`feature/scope-and-ammo-mesh`（基于 `core1.20.1` 最新 `74b55fd Merge pull request #2 from XColorful/feature/lod-and-attachment-mesh`，已包含 F01–F04）
- 基线：`core1.20.1`（`74b55fd`）；CGC 基线 `core1.20.1`（`f0991ebbb wiki: Remove unrelated events from timeline`）；上游参考 TacZ Mesh Loader `1.20.1`（`02f6997 Update 0.3.0`）
- 范围：TODO F05（瞄具 ocular / division mesh 模板渲染）、F06（弹药模型 mesh 支持）
- 提交数：2 个功能 commit + 1 个文档 commit
- 编译验证：
  - 命令：`cd D:/Github/CGC-Mixin-Mesh && JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
  - 结果：`BUILD SUCCESSFUL in 12s`，12 actionable tasks（6 executed，6 up-to-date）；`:core:compileJava`、`:forge-compat:compileJava`、`:forge-compat:reobfJar` 均成功，无编译错误与警告；Mixin annotation processor 生成 refmap（`mappings` 为空，目标均为 CGC 类且 `remap = false`）
- 运行时验证：**未执行**。未启动游戏 / 专用服务端，未做日志检查与游戏内测试；所有手动项见 `TESTING.md`，均未勾选。
- 新增 AI 标记：F05 `@PureAiGenerated` 11 处 / `@NeedHumanReview` 11 处；F06 `@PureAiGenerated` 6 处 / `@NeedHumanReview` 6 处；合计 17 / 17（统计范围 `74b55fd..f4ee379`，仅统计新增代码行）
- 平台 API 使用：未引入新的平台 API / import；新增客户端 Mixin `AttachmentModelRenderMixin`（CGC `_AttachmentModelRender`）与 `ClientAmmoIndexInstanceMixin`（CGC `ClientAmmoIndexInstance`），均复用 CGC `ClientRenderHelper` / `IrisCompat` / `ModelObject` 渲染体系；`core` 无 `net.minecraftforge.*` / `net.neoforged.*` import
- 推送状态：已推送 `origin/feature/scope-and-ammo-mesh`；PR https://github.com/XColorful/CGC-Mixin-Mesh/pull/3（待审查）

## 提交记录

| 顺序 | commit | 编号 | 功能 | 主要新增/修改 |
| --- | --- | --- | --- | --- |
| 1 | `af58342` | F05 | 瞄具 ocular / division mesh 模板渲染 | `ScopeMeshSupport`、`AttachmentModelRenderMixin`、`PolyMeshModel` 模板发射暂存 / 特殊组根判断、`MeshAttachmentSupport` 模型注册表；`cgcmmeshclient.mixins.json` 登记 |
| 2 | `f4ee379` | F06 | 弹药模型 mesh 支持 | `MeshAttachmentSupport` 通用模型挂接、`ClientAmmoIndexInstanceMixin`；`cgcmmeshclient.mixins.json` 登记 |
| 3 | 文档 commit | - | 文档与测试清单、Wiki | `TODO.md`、`TESTING.md`、`docs/branchs/feature/scope-and-ammo-mesh.md`、`docs/wiki/` 同步 `.wiki` |

## 实现说明

### F05（`af58342`）

- `PolyMeshModel` 新增 `suppressStencilSubtree` / `clearSuppressedStencilSubtree` 与 `isScopeStencilGroupRoot`：在 CGC 瞄具模板路径把特殊组交给 `renderSubtreeForStencil` 发射期间，暂时屏蔽普通 `compile` 路径对目标子树的网格发射，避免与 helper 重复绘制；`isHiddenForNormalPass` 先检查暂存子树，再沿用 division / ocular / ocular_ring 隐藏与子树排除规则。
- `MeshAttachmentSupport` 以 `WeakHashMap<AttachmentModelObject, PolyMeshModel>` 记录配件模型与网格模型对应关系，供模板路径查询；旧模型对象可随 GC 回收。
- 新增 `ScopeMeshSupport`（core，客户端模型层）：
  - `beginModelPartStencil`：目标部件路径末端骨骼属于 ocular / ocular_ring / division 分组且子树含网格时，调用 `PolyMeshModel.suppressStencilSubtree`；
  - `endModelPartStencil`：还原暂存状态前，在当前 GL 模板状态下取 CGC `ClientRenderHelper.GL.getModelBufferSource()`，应用路径父骨骼变换后调用 `PolyMeshModel.renderSubtreeForStencil` 发射网格，并按 CGC 写法通过 `IrisCompat.endBatch` / `bufferSource.endBatch()` 立即刷写缓冲。
- 新增 `AttachmentModelRenderMixin`（`forgeclient.mixin`，`remap = false`）：在 CGC `_AttachmentModelRender.renderModelPart` 的 `HEAD` / `RETURN` 注入上述衔接逻辑；保留 CGC 原有 cube 绘制、静态烘焙、`part.visible` 临时切换、颜色 / 深度掩码与模板测试状态，以及 `part.render` / 立即缓冲路径语义。
- `ocular_ring` 在 CGC 第三人称/手持同样由 `renderModelPart` 绘制，因此网格目镜环在相同位置发射；`ocular` / `division` 模板阶段按 CGC `renderBoth` / `renderScope` / `renderSight` 的模板条件发射。`scope_body` 网格保持 CGC 原生 `part.render` 路径绘制。
- `PolyMeshModel.renderSubtreeInBoneSpace` 与 `computeSubtreeBoundsInBoneSpace` 暂未在 CGC 1.20.1 中调用：该基线没有 TaCZ 1.2 `ScopeLensRenderer` 或 TSO 延迟绘制，保留给 F17 等后续兼容。

### F06（`f4ee379`）

- `MeshAttachmentSupport` 抽出私有 `loadAndAttach(ModelObject, ResourceLocation, String modelKind)`，供配件与弹药共用：
  - 原有 `attachPolyMesh(AttachmentModelObject, ResourceLocation)` 保持日志 `[cgcmmesh] Loaded poly_mesh attachment model '<路径>'`，并继续登记模型映射；
  - 新增 `attachPolyMesh(ModelObject, ResourceLocation, String modelKind)` 供弹药模型追加网格。
- 新增 `ClientAmmoIndexInstanceMixin`（`forgeclient.mixin`，`remap = false`）：在 `ClientAmmoIndexInstance.resetCache()` 对 `ammoModel`、`ammoEntityModel`、`ammoShellModel` 字段 `PUTFIELD` 之后分别注入，按 `AmmoDisplay.getModelLocation()`、`_AmmoEntityDisplay.getModelLocation()`、`_ShellDisplay.getModelLocation()` 调用挂接，日志分别为 `ammo model`、`ammo entity model`、`ammo shell model`。
- 不替换 `AmmoModelObject`（final 且无模型类型工厂），只向骨骼 `BedrockPart.cubes` 追加 `PolyMesh`：
  - 弹药物品：`AmmoItemRenderer` 非 GUI 3D 模型渲染路径（手部 / GROUND / FIXED 展示 / HEAD / NONE）由 `ModelObject.render` 统一编译网格；GUI 图标保持 CGC 原 slot 贴图路径；贴图使用 `AmmoDisplay.texture_location`；
  - 弹药实体：`GunProjectileRenderer._renderAmmoObject` 使用 `getAmmoEntityModel()` 与 `_AmmoEntityDisplay.texture_location`，网格随 `ModelObject.render` 的静态烘焙绘制；
  - 药壳：`ShellRender.renderSingleShell` 使用 `getAmmoShellModel()` 与 `_ShellDisplay.texture_location`，网格随 `ModelObject.render`（含第一人称分块烘焙）绘制。
- cube-only 模型（无 `poly_mesh`）、解析失败、异常模型保持原行为与错误日志；不新增依赖或美术资产。

## 文件清单

新增：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/ScopeMeshSupport.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/AttachmentModelRenderMixin.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/ClientAmmoIndexInstanceMixin.java`

修改：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMeshModel.java`（模板发射暂存、特殊组根判断）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshAttachmentSupport.java`（模型映射与通用挂接）
- `core/src/main/resources/cgcmmeshclient.mixins.json`（登记 `AttachmentModelRenderMixin`、`ClientAmmoIndexInstanceMixin`）
- `TODO.md`、`TESTING.md`、`docs/wiki/`（Wiki 同步本地 `.wiki`）

## 已知限制与后续项

- **半透明分层未实现（F09）**：弹药与瞄具的半透明骨骼网格仍随正常渲染管线绘制，未拆分 translucent 缓冲。
- **CGC 1.20.1 无独立镜头渲染器 / TSO**：F05 接入的是 CGC 模板遮罩流程（`renderBoth` / `renderScope` / `renderSight`）；`renderSubtreeInBoneSpace`、`computeSubtreeBoundsInBoneSpace` 未被调用，留给 F17 等延迟绘制 / 范围计算兼容。
- **AR 接管模板路径（F16）**：若扩展模组让 `AttachmentModelAR.renderBoth/renderScope/renderSight` 返回 `true`，`renderModelPart` 不会执行，F05 的网格模板发射也不会触发；需要 AR 兼容层（F16）接管。
- **动态隐藏 / 静态烘焙指纹**：`PolyMeshModel` 的 ocular / ocular_ring 隐藏标志与子树排除未纳入 CGC 静态烘焙指纹失效，待 F08 / 后续统一处理。
- **弹药 GUI 图标**：GUI 中 CGC 使用 slot 贴图而非 3D 模型，因此网格不会出现在 GUI 物品图标中；3D 模型（含 mesh）用于手部、掉落物、展示框与展示上下文。
- **弹药模型挂接时机**：通过 `ClientAmmoIndexInstance.resetCache()` 字段赋值后注入，覆盖 CGC 创建三类 `AmmoModelObject` 的路径；不修改 final 的 `AmmoModelObject` 本身。
- **未接入项**：方块（F07 阻塞）、附加弹匣（F08）、半透明分层（F09）、配置与统计（F13–F15）尚未实现。
- **未做运行时验证**：Mixin 注入点、模板遮罩、瞄具目镜 / 准心、弹药三类模型显示与纹理需按 `TESTING.md` 在游戏中确认。

## 测试状态

- 未执行任何游戏内 / 服务端运行时测试。
- 待测试项见根目录 [TESTING.md](../../TESTING.md) 的「当前测试」F05 / F06 部分，全部为 `- [ ]`；历史 F03 / F04 / F01 / F02 未测试项保留在「堆积测试」。
- 已测试通过项：无（待用户测试后回填并归档到本节）。

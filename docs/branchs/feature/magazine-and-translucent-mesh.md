# 分支处理记录：feature/magazine-and-translucent-mesh

> 本文件保存 `feature/magazine-and-translucent-mesh` 分支的处理记录、待测试项、测试状态与 PR 进度。
> 后续测试与 PR 进展请直接更新本文件，不要只留在对话记录中。
> 游戏内测试主清单见根目录 [TESTING.md](../../TESTING.md)（可直接勾选）；本文件的测试项为分支备份记录。
> Wiki 位于 `docs/wiki/` 并已同步到本地 `../CGC-Mixin-Mesh.wiki/`（CC-BY-SA-4.0）。

## 基本信息

- 分支：`feature/magazine-and-translucent-mesh`（基于 `core1.20.1` 最新 `8b95e0c Merge pull request #4`，已包含 F01–F06、F13–F15）
- 基线：`core1.20.1`（`8b95e0c`）；CGC 基线 `core1.20.1`（`f0991ebbb`）；上游参考 TacZ Mesh Loader `1.20.1`（`02f6997 Update 0.3.0`）
- 范围：TODO F08（附加弹匣动画 mesh 支持）、F09（半透明 mesh 分层与批量刷写）
- 提交数：2 个功能 commit（F08 → F09）+ 1 个文档 commit
- 编译验证：
  - 命令：`cd D:/Github/CGC-Mixin-Mesh && JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
  - 结果：F08 commit 后 `BUILD SUCCESSFUL in 17s`（修复构造器注解误用后重跑 `BUILD SUCCESSFUL in 13s`）；F09 commit 后 `BUILD SUCCESSFUL in 14s`，修复 Mixin 公开目标类写法警告后最终 `BUILD SUCCESSFUL in 13s`（12 actionable tasks：6 executed，6 up-to-date）；无编译错误与警告，Mixin annotation processor 生成 refmap
- 运行时验证：**未执行**。未启动游戏 / 专用服务端，未做日志检查与游戏内测试；所有手动项见 `TESTING.md`，均未勾选。
- 新增 AI 标记：F08 `@PureAiGenerated` 11 处 / `@NeedHumanReview` 11 处；F09 `36 / 36`；合计 47 / 47（统计范围 `8b95e0c..46f1b31`，仅统计新增代码行）
- 平台 API 使用：
  - `core` 无 `net.minecraftforge.*` / `net.neoforged.*` import；只使用 CGC API / 封装（`ClientRenderHelper`、`ClientRenderUtils.RenderType_`、`IrisCompat`、`IModelComponentRenderer`、`IEvent` / `EventType`）与 Minecraft 原版 API（`ModelObject`、`BedrockPart`、`RenderType`、`MultiBufferSource`、`Minecraft.renderBuffers()`）。
  - 新增客户端 Mixin 均位于 `forgeclient.mixin` 且 `remap = false`：`GunLoaderMixin`（`_GunLoader.renderAdditionalMagazine`）、`ClientRenderUtilsRenderTypeMixin`（`ClientRenderUtils$RenderType_` 工厂）、`ModelObjectRenderMixin`（`ModelObject.render`）；扩展既有 `AttachmentModelRenderMixin`（`_AttachmentModelRender.renderModelPart`）；未直接调用新的 Forge API，未新增依赖。
- 推送状态：已推送 `feature/magazine-and-translucent-mesh` 与本地 wiki。
- PR：https://github.com/XColorful/CGC-Mixin-Mesh/pull/5（待审查）

## 提交记录

| 顺序 | commit | 编号 | 功能 | 主要新增/修改 |
| --- | --- | --- | --- | --- |
| 1 | `3b34bef` | F08 | 附加弹匣动画 mesh 支持 | `AdditionalMagazineMeshRenderer`、`GunLoaderMixin`、`PolyMeshModel` 弹匣子树发射/屏蔽、`MeshAttachmentSupport` 统一弱引用注册表、`MeshGunModelObject` 登记 |
| 2 | `46f1b31` | F09 | 半透明 mesh 分层与批量刷写 | `MeshRenderContext`、`MeshRenderTypeTextures`、`TranslucentMeshSupport`、`MeshTranslucentBatch`、`PolyMesh` 半透明编译、`PolyMeshModel` 半透明遍历、`ModelObjectRenderMixin`、`ClientRenderUtilsRenderTypeMixin`、`AttachmentModelRenderMixin` 模板半透明 |
| 3 | 文档 commit | - | 文档、测试清单、Wiki | `TODO.md`、`TESTING.md`、本分支记录、`docs/wiki/` 并同步本地 `.wiki` |

## 实现说明

### F08（`3b34bef`）

- CGC 原始附加弹匣路径：`GunModelObject` 为 `MAG_ADDITIONAL` 设置 `renderAdditionalMagazine` 功能渲染器，渲染 `additional_magazine` 自身 + 子骨骼与 `magazine` 副本的 cube；`ModelAdditionalMagazineListener` 在换弹动画关键帧将 `additionalMagazineNode.visible` 置 true，`cleanAnimationTransform` 置 false。
- 新增 `forgeclient.mixin.GunLoaderMixin`：在 `_GunLoader.renderAdditionalMagazine` 返回时，仅对 `MeshGunModelObject` 包装原 `IModelComponentRenderer` 为 `AdditionalMagazineMeshRenderer`。因为构造功能渲染器早于 `loadPolyMesh`，包装器在每次 `render` 时通过 `MeshAttachmentSupport.getPolyMeshModel(gunModel)` 动态查询 `PolyMeshModel`，无需修改 `GunModelObject` 字段可见性。
- `AdditionalMagazineMeshRenderer.render`：
  1. 未加载网格或无弹匣子树网格时直接调用原渲染器，cube-only / 无网格模型行为不变；
  2. 调用原渲染器前 `PolyMeshModel.beginMagazineMeshSuppression` 临时把 `additional_magazine` 与 `magazine` 子树的骨骼加入普通编译屏蔽集（`isHiddenForNormalPass`），避免原渲染器里的 `BedrockPart.compile` 隐式重画 mesh；`finally` 后 `endMagazineMeshSuppression` 恢复；
  3. 原渲染器返回后调用 `PolyMeshModel.renderMagazineSubtrees`，在同一 `poseStack`（CGC 已施加 `additional_magazine` 自身变换）、同一 `light` / `overlay` 下发射 `additional_magazine` 子树与可见 `magazine` 副本的网格。根骨骼不再重复施加自身变换，子骨骼按树施加，与 CGC cube 的 `compile` + `part.render` 口径一致。
- 可见性与动画时序继续由原渲染器和 CGC 监听器决定：`additional_magazine` 不可见时不发射，换弹结束后隐藏；原 cube 绘制与 `cgc$collectImmediate` 的即时块 / 烘焙处理不变；在烘焙状态段（`renderStatus` 写 `DiscardVertexConsumer`）中包装器同样写入网格，触发原有整棵子树即时绘制标记。
- 弹匣功能渲染器在 `renderStatus`（状态段）与即时绘制 / 首次绘制阶段都会被调用，包装器无额外缓存状态，仅临时屏蔽集合在 `try/finally` 内使用。

### F09（`46f1b31`）

- 半透明识别：沿用 `PolyMeshModel` 解析阶段已有的 `translucentBones` / `hasTranslucentMeshes`（骨骼名小写后包含 `translucent`），`PolyMesh.isTranslucent()` 标记。
- 普通路径抑制：`MeshRenderContext` 维护栈式上下文，`ModelObjectRenderMixin` 在 `ModelObject.render` 前后进入 / 退出；当当前 `RenderType` 可解析出来源贴图时，抑制普通编译路径发射半透明骨骼（`PolyMesh.compile` 跳过）。`MeshRenderContext` 支持嵌套（枪械渲染委托中渲染配件 / 弹壳 / 弹药模型）。贴图无法解析时退回不抑制，保持旧行为，避免半透明网格丢失。
- RenderType 贴图解析：`ClientRenderUtilsRenderTypeMixin` 拦截 CGC `ClientRenderUtils.RenderType_` 的 `entityCutout` / `entitySolid` / `entityTranslucent` / `entityTranslucentCull` / `itemEntityTranslucentCull` / `energySwirl` 工厂，以 RenderType 实例身份为键在 `MeshRenderTypeTextures` 记录贴图；模型渲染时据此构造 `ClientRenderUtils.RenderType_.entityTranslucentCull(texture)` 作为半透明层 RenderType。
- 半透明发射入口 `TranslucentMeshSupport`：
  - `renderModelTranslucent`：在 `ModelObject.render` 返回时按模型根姿态遍历 `ModelObject.getShouldRender()`，调用 `PolyMeshModel.renderModelTranslucent` 仅发射半透明骨骼网格（尊重骨骼可见性、排除、ocular / ocular_ring / division 隐藏组与发光）；同时通过 `renderModelTranslucent` 内的附加弹匣逻辑在 `additional_magazine` 姿态下复制 `additional_magazine` 与 `magazine` 副本的半透明网格（F08 联动）。
  - `renderModelPartStencilTranslucent`：在 `_AttachmentModelRender.renderModelPart` 返回时（模板测试仍生效）经 `PolyMeshModel.renderSubtreeForStencilTranslucent` 发射半透明网格并立即刷写，覆盖 `ocular` / `ocular_ring` / `division` 特殊组与 `scope_body` 等普通模板部件。`ScopeMeshSupport` 的 `renderSubtreeForStencil` 现在只发射非半透明网格；模板半透明在 `AttachmentModelRenderMixin` 的 `RETURN` 注入中紧接其后发射。
- 刷写策略（`TranslucentMeshSupport.flushImmediate` 与 `MeshTranslucentBatch`）：
  - 立即路径：优先 `IrisCompat.endBatch(bufferSource)`（兼容 Iris / Oculus 接管），否则 `bufferSource.endBatch(translucentRenderType)` 只刷写半透明类型；用于第一人称、光影 / Iris 已启用、模板缓冲源、GUI、非原版全局缓冲源。
  - 延迟批量路径：非第一人称、非 GUI、未启用光影且 `bufferSource == Minecraft.getInstance().renderBuffers().bufferSource()` 时，仅记录待刷写贴图 `MeshTranslucentBatch.markPending(texture)`；通过 CGC `EventType.RENDER_LEVEL_STAGE_EVENT` 监听 `RenderLevelStage.AFTER_ENTITIES` 阶段，按贴图去重后统一 `endBatch(entityTranslucentCull(texture))`。复用 CGC 事件注册（`CgcmMeshClient.onClientSetup`）。
- 静态烘焙：普通 `PolyMesh.compile` 在烘焙期间同样跳过半透明骨骼，因此 CGC 的 cube / 不透明网格继续进入静态烘焙 VBO；半透明网格当前每帧以 CPU 顶点发射（未拆分第二套静态烘焙缓存），见已知限制。

## 文件清单

新增：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/AdditionalMagazineMeshRenderer.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshRenderContext.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshRenderTypeTextures.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshTranslucentBatch.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/TranslucentMeshSupport.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/GunLoaderMixin.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/ClientRenderUtilsRenderTypeMixin.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/ModelObjectRenderMixin.java`
- `docs/branchs/feature/magazine-and-translucent-mesh.md`

修改：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMeshModel.java`（弹匣子树屏蔽/发射、半透明遍历、模板半透明、附加弹匣半透明副本）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMesh.java`（普通编译抑制半透明、`compileTranslucent`）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshAttachmentSupport.java`（统一模型到 `PolyMeshModel` 弱引用注册表）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshGunModelObject.java`（登记 `PolyMeshModel`）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/CgcmMeshClient.java`（注册 `MeshTranslucentBatch` 渲染阶段事件）
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/AttachmentModelRenderMixin.java`（模板部件半透明上下文与立即发射）
- `core/src/main/resources/cgcmmeshclient.mixins.json`（登记 3 个新 Mixin）
- `TODO.md`、`TESTING.md`、`docs/wiki/Home.md`、`docs/wiki/feature/Poly-mesh.md`、`docs/wiki/feature/Config-and-stats.md`（Wiki 版本升至 `0.0.0`.5 并同步本地 `.wiki`）

## 已知限制与后续项

- **F08 仅包装 `MeshGunModelObject`**：`GunLoaderMixin` 只对 `MeshGunModelObject` 安装包装渲染器；其他扩展模组自定义枪械模型类型不包含 mesh，无需包装。附加弹匣子树内部若嵌套其他 functional 替换节点，`renderMagazineBones` 按骨骼树直接发射网格，不执行其功能回调；常规弹匣模型不含此类节点。
- **F08 与 F09 联动**：普通 cutout 路径的弹匣网格在功能渲染器内发射；半透明弹匣网格需要在 `ModelObject.render` 的模型级半透明 pass 中按附加弹匣姿态再发射一次（`renderAdditionalMagazineTranslucent`），依赖 F09 已注册的模型级上下文。若 `RenderType` 贴图无法解析而退回普通管线，`renderMagazineSubtrees` 会像旧行为一样发射全部网格（不拆分）。
- **F08 AR 路径**：AR 接管绘制（F16）尚未实现，本分支未修改 AR 路径；若未来接入 AR，需同步覆盖附加弹匣与半透明层。
- **F09 判定与性能**：半透明骨骼仅按骨骼名包含 `translucent` 识别（与上游一致），不读取纹理 alpha / 材质；半透明网格未进入 CGC 静态烘焙 VBO，静态场景中每帧按 CPU 顶点发射，数量大时可能增加 CPU / 提交开销；cube / 不透明网格仍走静态烘焙。
- **F09 贴图解析范围**：仅记录通过 CGC `ClientRenderUtils.RenderType_` 创建的 `RenderType`；通过其他方式直接构造 `RenderType` 的 addon / 调用无法解析贴图时退回旧普通管线（不拆分、不丢失网格）。资源重载后 RenderType 实例映射保留，未额外实现清理 / 失效。
- **F09 刷写与兼容**：延迟批量刷写仅适用于世界场景原版全局 `bufferSource`；`BufferSource` 在后续切换不同 RenderType 时可能提前刷写同一贴图的批次（原版语义），`AFTER_ENTITIES` 刷写剩余待刷写项。光影 / Iris 场景统一走 `IrisCompat.endBatch(bufferSource)` 立即刷写。模板部件半透明依赖 `_AttachmentModelRender.renderModelPart`，`AttachmentModelAR` 接管路径（F16）未覆盖。
- **未做运行时验证**：F08 / F09 的渲染结果、Mixin 注入、模板与光影行为均需按 `TESTING.md` 在游戏中确认。

## 测试状态

- 未执行任何游戏内 / 服务端运行时测试。
- 待测试项见根目录 [TESTING.md](../../TESTING.md) 的「当前测试」F08 / F09 部分，全部为 `- [ ]`；上一分支 `feature/render-config-and-stats` 的 F15 / F13 / F14 待测试项已移入「堆积测试」对应分组，更早分支项保留在「堆积测试」。
- 已测试通过项：无（待用户测试后回填并归档到本节）。

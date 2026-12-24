# 分支处理记录：feature/lod-and-attachment-mesh

> 本文件保存 `feature/lod-and-attachment-mesh` 分支的处理记录、待测试项、测试状态与 PR 进度。
> 后续测试与 PR 进展请直接更新本文件，不要只留在对话记录中。
> 游戏内测试主清单见根目录 [TESTING.md](../../TESTING.md)（可直接勾选）；本文件的测试项为分支备份记录。
> Wiki 位于 `docs/wiki/` 并已同步到本地 `../CGC-Mixin-Mesh.wiki/`（CC-BY-SA-4.0）。

## 基本信息

- 分支：`feature/lod-and-attachment-mesh`（基于 `origin/core1.20.1`，含已合并 PR #1 的 F01 / F02）
- 基线：`origin/core1.20.1`（`677f5c3 Merge pull request #1 from XColorful/feature/core-mesh-support`）；CGC 基线 `core1.20.1`（`f0991ebbb wiki: Remove unrelated events from timeline`）；上游参考 TacZ Mesh Loader `1.20.1`（`02f6997 Update 0.3.0`）
- 范围：TODO F03（LOD 模型 mesh 支持）、F04（配件模型 mesh 接入）
- 提交数：2 个功能 commit + 1 个文档 commit
- 编译验证：
  - 命令：`JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
  - 结果：`BUILD SUCCESSFUL`，`:core:compileJava` / `:forge-compat:compileJava` 无编译错误与警告，`:forge-compat:reobfJar` 执行完成；Mixin annotation processor 生成 refmap（目标均为 CGC 类且 `remap = false`）
- 运行时验证：**未执行**。未启动游戏 / 专用服务端，未做日志检查与游戏内测试；所有手动项见 `TESTING.md`，均未勾选。
- 新增 AI 标记：F03 `@PureAiGenerated` 6 处 / `@NeedHumanReview` 6 处；F04 `@PureAiGenerated` 1 处 / `@NeedHumanReview` 1 处；合计 7 / 7（统计范围 `677f5c3..dc650ae`，仅统计新增代码行）
- 平台 API 使用：未引入新的平台 API / import；仅新增客户端 Mixin 注入 CGC `ClientAttachmentIndexInstance` 与扩展 `GunDisplayInstanceMixin`，`core` 无平台 import
- 推送状态：已推送 `origin/feature/lod-and-attachment-mesh`；PR https://github.com/XColorful/CGC-Mixin-Mesh/pull/2（待审查）

## 提交记录

| 顺序 | commit | 编号 | 功能 | 主要新增/修改 |
| --- | --- | --- | --- | --- |
| 1 | `7281478` | F03 | LOD 模型 mesh 支持 | `MeshAttachmentSupport`；`GunDisplayInstanceMixin` LOD 自动探测；`ClientAttachmentIndexInstanceMixin` 配件 LOD 挂接；`cgcmmeshclient.mixins.json` 登记 |
| 2 | `dc650ae` | F04 | 配件模型 mesh 接入 | `ClientAttachmentIndexInstanceMixin` 普通配件模型挂接 |
| 3 | 文档 commit | - | 文档与测试清单 | `TODO.md`、`TESTING.md`、`docs/branchs/feature/lod-and-attachment-mesh.md`、`docs/wiki/` 同步 `.wiki` |

## 实现说明

### F03（`7281478`）

- `GunDisplayInstanceMixin` 扩展：除原有 `gunModel` 赋值点外，在 `GunDisplayInstance.resetCache()` 的 `gunModelLod` 字段 `PUTFIELD` 之后注入：
  - 仅当 display 未显式指定模型类型或指定 `default`，且当前 LOD 模型为精确 `GunModelObject` 类型时考虑替换；
  - 通过 `lod_display.model` 定位模型 JSON，探测 `poly_mesh` 并以 `MeshGunModelObject.fromPojo` 加载，成功挂接网格（`hasMeshData()`）才替换 `gunModelLod`；
  - 替换发生在 CGC 计算 LOD 枪口火焰修正与绑定回退定位组之前；LOD 纹理仍由 CGC 渲染端按 `lod_display.texture` 传入，不使用 TaCZ `lodModel` Pair 结构；
  - 显式 `mesh` 类型 LOD 继续经 `MeshGunModelType` 创建 `MeshGunModelObject`；其他自定义类型不替换。
- 新增 `MeshAttachmentSupport`（`core/.../client/model/mesh/`）：按 `GeoMeshResource` 规则探测并解析原始模型 JSON，构造 `PolyMeshModel` 并调用 `attach(model.getShouldRender())`，只向 `BedrockPart.cubes` 追加 `PolyMesh`；无网格 / 解析失败 / 异常时返回 false 保留 cube-only 模型。
- 新增 `ClientAttachmentIndexInstanceMixin`（`forgeclient.mixin`，`remap = false`）：在 `ClientAttachmentIndexInstance.resetCache()` 的 `attachmentModelLod` 字段 `PUTFIELD` 之后，读取 `AttachmentDisplay.getLodDisplay().getModelLocation()` 调用 `MeshAttachmentSupport.attachPolyMesh`。
- 由于 `AttachmentModelObject` 为 final 类且无模型类型工厂，不替换模型对象，仅追加网格几何，保留 CGC 原纹理、LOD 纹理与 cube-only 回退。
- `cgcmmeshclient.mixins.json` 登记 `ClientAttachmentIndexInstanceMixin`。

### F04（`dc650ae`）

- `ClientAttachmentIndexInstanceMixin` 新增普通配件模型注入：在 `ClientAttachmentIndexInstance.resetCache()` 的 `attachmentModel` 字段 `PUTFIELD` 之后，按 `AttachmentDisplay.getModelLocation()` 调用 `MeshAttachmentSupport.attachPolyMesh`。
- 挂接只追加几何到 CGC 已构建的 `BedrockPart` 树：不替换 `AttachmentModelObject`，保留 cube-only 模型、`enableScope` / `enableSight`、`scopeBodyPath`、`ocularRingPath`、`divisionOcularEntries` 与 scope view 路径等 CGC 原生解析结果。
- 因网格以 `IBedrockCube` 挂在 `BedrockPart.cubes`，正常配件渲染（`AttachmentRender`）、独立物品渲染（`AttachmentItemRenderer` 的 GUI / FIXED / GROUND / 手部与第三人称）以及 `_AttachmentModelRender` 的第一人称 scope/sight 模板路径均复用 CGC 现有 `part.render` / 静态烘焙管线，不建立并行渲染器。
- CGC 原有的 `division` 可见性隐藏与 `renderModelPart` 临时显示逻辑继续生效；`division` 网格的模板渲染需 F05 调用 `renderSubtreeForStencil`，当前不在正常 pass 绘制。

## 文件清单

新增：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/MeshAttachmentSupport.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/ClientAttachmentIndexInstanceMixin.java`

修改：

- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/GunDisplayInstanceMixin.java`（LOD 自动探测与公共替换辅助方法）
- `core/src/main/resources/cgcmmeshclient.mixins.json`（登记 `ClientAttachmentIndexInstanceMixin`）

## 已知限制与后续项

- **瞄具模板未接入（F05）**：`division` 网格在 `PolyMesh.compile` 中始终从正常渲染路径排除，而 CGC `_AttachmentModelRender` 的模板路径目前通过 `part.render` 绘制；在 F05 接入 `renderSubtreeForStencil` / `renderSubtreeInBoneSpace` 前，`division` 网格不会进入 scope/sight 模板（`ocular` / `ocular_ring` / `scope_body` 随 CGC `part.render` 路径绘制）。`ocular` / `ocular_ring` / `division` 动态隐藏与静态烘焙指纹失效同样待 F05 / F08。
- **半透明分层未实现（F09）**：半透明网格仍随正常渲染管线绘制。
- **配件网格挂接时机**：通过 `ClientAttachmentIndexInstance.resetCache()` 字段赋值后注入，覆盖 CGC 当前创建 `AttachmentModelObject` 的全部路径（仅此一处 `fromPojo`）；未修改 final 的 `AttachmentModelObject` 本身。
- **枪械 LOD 显式自定义模型类型**：自动探测只针对默认类型；显式 `mesh` 类型通过 `MeshGunModelType` 创建并由 `MeshGunModelObject.resetCache()` 反查模型位置加载，其他自定义类型保持原模型。
- **弹药（F06）、方块（F07 阻塞）、附加弹匣（F08）** 尚未接入。
- **未做运行时验证**：Mixin 字段注入点、LOD 纹理、配件模板与静态烘焙行为需按 `TESTING.md` 在游戏中确认。

## 测试状态

- 未执行任何游戏内 / 服务端运行时测试。
- 待测试项见根目录 [TESTING.md](../../TESTING.md) 的「当前测试」F03 / F04 部分，全部为 `- [ ]`。
- 已测试通过项：无（待用户测试后回填并归档到本节）。

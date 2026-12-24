# 分支处理记录：feature/render-config-and-stats

> 本文件保存 `feature/render-config-and-stats` 分支的处理记录、待测试项、测试状态与 PR 进度。
> 后续测试与 PR 进展请直接更新本文件，不要只留在对话记录中。
> 游戏内测试主清单见根目录 [TESTING.md](../../TESTING.md)（可直接勾选）；本文件的测试项为分支备份记录。
> Wiki 位于 `docs/wiki/` 并已同步到本地 `../CGC-Mixin-Mesh.wiki/`（CC-BY-SA-4.0）。

## 基本信息

- 分支：`feature/render-config-and-stats`（基于 `core1.20.1` 最新 `d75c903 Merge pull request #3 from XColorful/feature/scope-and-ammo-mesh`，已包含 F01–F06）
- 基线：`core1.20.1`（`d75c903`）；CGC 基线 `core1.20.1`（`f0991ebbb wiki: Remove unrelated events from timeline`）；上游参考 TacZ Mesh Loader `1.20.1`（`02f6997 Update 0.3.0`）
- 范围：TODO F13（阴影 pass 跳过 mesh 开关）、F14（周期性渲染统计日志）、F15（客户端配置与热重载，非 AR 部分）
- 提交数：3 个功能 commit（F15 → F13 → F14，按依赖顺序提交）+ 1 个文档 commit
- 编译验证：
  - 命令：`cd D:/Github/CGC-Mixin-Mesh && JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
  - 结果：三个功能 commit 各自编译通过；最终再次运行 `BUILD SUCCESSFUL in 10s`（12 actionable tasks：5 executed，7 up-to-date，`:forge-compat:compileJava` 与 `:forge-compat:reobfJar` 均成功），此前完整构建 `BUILD SUCCESSFUL in 16s`；无编译错误与警告；Mixin annotation processor 生成 refmap（`mappings` 为空，目标均为 CGC 类且 `remap = false`）
- 运行时验证：**未执行**。未启动游戏 / 专用服务端，未做日志检查与游戏内测试；所有手动项见 `TESTING.md`，均未勾选。
- 新增 AI 标记：F15 `@PureAiGenerated` 7 处 / `@NeedHumanReview` 7 处；F13 `2 / 2`；F14 `17 / 17`；合计 26 / 26（统计范围 `d75c903..fbbb094`，仅统计新增代码行）
- 平台 API 使用：
  - 配置复用 CGC `CustomGun.getModConfigSpecBuilder()` → `IModConfigSpecBuilder` / `ModConfigType.CLIENT`，由 CGC 平台层 `ForgeModConfigSpecBuilder` 注册为 Forge 客户端配置，未新增直接 `net.minecraftforge.*` 配置 API import。
  - 统计帧边界复用 CGC `EventType.RENDER_FRAME_EVENT` 与 `CustomGun.getEventRegister()`。
  - 光影 pass 判定复用 CGC `IrisCompat.isRenderShadow()` / `isUsingRenderPack()`。
  - 新增客户端 Mixin `StaticBakeMixin`（CGC `StaticBake.eligible` / `drawMesh`）与 `BakedMeshMixin`（CGC `BakedMesh.bake`），`remap = false`，无新的平台 API 直接调用；`core` 无 `net.minecraftforge.*` / `net.neoforged.*` import。
- 推送状态：已推送 `origin/feature/render-config-and-stats`，wiki 已推送；PR https://github.com/XColorful/CGC-Mixin-Mesh/pull/4（待审查）

## 提交记录

| 顺序 | commit | 编号 | 功能 | 主要新增/修改 |
| --- | --- | --- | --- | --- |
| 1 | `075db7b` | F15 | 客户端配置与热重载 | `MeshClientConfig`、`ForgeClientMeshConfig`；`CgcmMeshForgeClient.init` 注册客户端配置 |
| 2 | `e23e47d` | F13 | 阴影 pass 跳过 mesh 开关 | `PolyMesh.emit` 阴影 pass 早退、`StaticBakeMixin` 关闭阴影 pass 静态烘焙、`cgcmmeshclient.mixins.json` 登记 |
| 3 | `fbbb094` | F14 | 周期性渲染统计日志 | `MeshRenderStats`、`PolyMesh` 顶点计数、`StaticBakeMixin.drawMesh` 绘制计数、`BakedMeshMixin` 烘焙标记、`CgcmMeshClient` 注册帧事件 |
| 4 | 文档 commit | - | 文档、测试清单、Wiki | `TODO.md`、`TESTING.md`、本分支记录、`docs/wiki/` 并同步本地 `.wiki` |

## 实现说明

### F15（`075db7b`）

- 新增 `client.config.MeshClientConfig`：
  - 通过 CGC `IModConfigSpecBuilder` 定义 `shaders.renderMeshShadows`（默认 `false`）与 `debug.debugStats`（默认 `true`），不缓存读取结果，由 Forge 自动重载配置后即时生效。
  - `renderMeshShadows()` 读取失败回退 `false`；`debugStats()` 读取失败回退 `false`；`skipMeshInThisShadowPass()` 在配置未加载 / 读取失败或未处于光影阴影 pass 时返回 `false`，保持原渲染行为。
  - AR 配置项 `arMode` / `arModeWithShaders` / `arForScopes` 依赖 F16，未注册，避免“可改但无效”。
- 新增 `forgeclient.config.ForgeClientMeshConfig`：在平台客户端入口 `CgcmMeshForgeClient.init`（模组构造期）调用 `CustomGun.getModConfigSpecBuilder()`，经 `MeshClientConfig.init` 定义后 `buildAndRegister(ModConfigType.CLIENT)`，生成 `config/cgcmmesh-client.toml`。

### F13（`e23e47d`）

- `PolyMesh.emit`（`compile` / `compileAlways` / `compileDoubleSided` 的共同出口）开头检查 `MeshClientConfig.skipMeshInThisShadowPass()`，命中时跳过所有网格顶点发射。
- 新增 `forgeclient.mixin.StaticBakeMixin`：在 `StaticBake.eligible()` 返回时，若 `skipMeshInThisShadowPass()` 为真则改为 `false`，使 `ModelObject.render`（整模 / 第一人称分块）与 `_AttachmentModelRender.renderModelPart` 在阴影 pass 退回即时渲染路径；即时路径的 cube 仍正常渲染并投射阴影，`PolyMesh` 自身跳过发射。
- **限制**：CGC 静态烘焙把同一模型的 cube 与 mesh 烘进同一个 VBO，无法只过滤 mesh 顶点；当前方案在跳过 mesh 阴影的整个阴影 pass 内让所有模型（含纯 cube 模型）退回即时路径，不保留 cube-only 静态烘焙缓存。完整拆分 mesh / cube 烘焙层需要改动 CGC 静态烘焙缓存结构，留待后续处理；未开启光影或 `renderMeshShadows=true` 时不受影响。

### F14（`fbbb094`）

- 新增 `client.util.MeshRenderStats`（实现 CGC `IEventHandler`），在 `CgcMeshClient.onClientSetup` 注册到 `EventType.RENDER_FRAME_EVENT`：
  - `debug.debugStats=false` 时不再打印并重置计时器（静默清零周期计数），重新开启后从零开始统计。
  - 开启时每 5 秒输出 `[cgcmmesh-debug] [render-stats] FPS=... | normal[pass=0]: cpuVertices/frame=... vboDraws/frame=... arMeshDraws/frame=0 arMeshBuilds/5s=0 | shadow[pass=1]: ...`，打印后清零计数与帧数。
- 计数接线：
  - `PolyMesh.emit`（实际发射前，已跳过 F13 阴影跳过的路径）累加 `cpuVertices`（双面计入两份），并在 CGC 静态烘焙期间标记本次烘焙包含网格；
  - `StaticBakeMixin` 在 `StaticBake.drawMesh` 成功返回后，按 `MeshRenderStats.onBakedMeshDrawn` 统计“含网格的烘焙 VBO 绘制次数” `vboDraws`；
  - `BakedMeshMixin` 在 `BakedMesh.bake(...)` 私有实现（public `bake` / `bakePatchable` 的统一入口）进入 / 返回时追踪当前烘焙是否发射过网格，并把结果 `BakedMesh` 登记到弱引用表，使 `drawMesh` 能区分是否包含 mesh。
  - AR 相关 `arMeshDraws` / `arMeshBuilds` 保留日志字段，F16 前固定为 `0`。
- 未新增平行渲染器 / 探针基础设施，仅复用 CGC `RENDER_FRAME_EVENT`、`StaticBake` / `BakedMesh` 实际路径与 `IrisCompat.isRenderShadow()`。

## 文件清单

新增：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/config/MeshClientConfig.java`
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/util/MeshRenderStats.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/config/ForgeClientMeshConfig.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/StaticBakeMixin.java`
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/BakedMeshMixin.java`
- `docs/branchs/feature/render-config-and-stats.md`
- `docs/wiki/feature/Config-and-stats.md`（同步到 `../CGC-Mixin-Mesh.wiki/Config-and-stats.md`）

修改：

- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/model/mesh/PolyMesh.java`（阴影跳过、CPU 顶点计数）
- `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/CgcmMeshClient.java`（注册 `MeshRenderStats` 帧事件）
- `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/CgcmMeshForgeClient.java`（构造期注册客户端配置）
- `core/src/main/resources/cgcmmeshclient.mixins.json`（登记 `StaticBakeMixin`、`BakedMeshMixin`）
- `TODO.md`、`TESTING.md`、`docs/wiki/Home.md`、`docs/wiki/_Sidebar.md`、`docs/wiki/feature/Poly-mesh.md`（Wiki 版本升至 `0.0.0`.4 并同步本地 `.wiki`）

## 已知限制与后续项

- **F13 阴影跳过退回即时路径**：`renderMeshShadows=false` 时阴影 pass 内所有 CGC 模型（含纯 cube 模型）都退回即时渲染而非静态烘焙 VBO；cube 阴影正确但可能增加阴影 pass CPU 开销。完整拆分 cube / mesh 烘焙层待后续。
- **F13 依赖光影兼容注入**：`IrisCompat.isRenderShadow()` / `isUsingRenderPack()` 在本 CGC 基线上为空实现，需安装 CGC 光影兼容组件（如 CGC Compat Shader / Oculus 分支）后才判定为阴影 pass；未安装时按非阴影 pass 处理。
- **F14 VBO 绘制口径**：CGC 将 cube 与 mesh 烘焙在同一 VBO，`vboDraws` 统计含网格烘焙 VBO 的绘制次数，不是独立的 mesh-only VBO；不统计 cube 部分、烘焙 / 上传耗时；`arMeshDraws` / `arMeshBuilds` 在 F16 前为 0。
- **F14 烘焙异常保护**：`BakedMeshMixin` 通过 `@Inject(HEAD/RETURN)` 维护烘焙嵌套栈，极端情况下若烘焙抛异常会跳过 `RETURN` 清理（与 CGC 渲染崩溃同级别问题，未额外加 catch）。
- **F15 AR 配置未注册**：`accelerated_rendering.arMode` / `arModeWithShaders` / `arForScopes` 依赖 F16，当前版本不提供。
- **未做运行时验证**：配置注册 / 热重载、阴影跳过、统计 Mixin 注入与计数口径需按 `TESTING.md` 在游戏中确认。

## 测试状态

- 未执行任何游戏内 / 服务端运行时测试。
- 待测试项见根目录 [TESTING.md](../../TESTING.md) 的「当前测试」F15 / F13 / F14 部分，全部为 `- [ ]`；历史 F05 / F06 已移入「堆积测试」`feature/scope-and-ammo-mesh` 分组，更早分支项保留在「堆积测试」。
- 已测试通过项：无（待用户测试后回填并归档到本节）。

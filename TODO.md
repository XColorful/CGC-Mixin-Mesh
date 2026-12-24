# TODO

CGC Mixin Mesh（上游基线：TacZ Mesh Loader，上游仓库 [VellEagle/TacZMeshLoader](https://github.com/VellEagle/TacZMeshLoader)，分支 `1.20.1`，提交 `02f6997 Update 0.3.0`）功能统计与 CGC 接入评估。CGC 基线为 `Custom-Gun-Continued` `core1.20.1`（提交 `f0991ebbb`）。

上游 `mods.toml` 声明版本 `0.3.0`，依赖 TaCZ `1.2.0+`（强制 CLIENT）；`gradle.properties` 的 `mod_version` 仍为 `1.0.0`，本文以 `mods.toml` 与提交记录为准。

状态说明：

- **⚠️ 待办**：尚未在 CGC Mixin Mesh 实现；CGC 侧具备对应结构，可通过 CGC 公开 API/事件或 Mixin CGC 内部实现接入。
- **✅ 已完成**：已在 CGC Mixin Mesh 实现。
- **✅ CGC 已内置**：CGC 本体已提供等价功能，无需迁移。
- **❌ 阻塞**：不能直接接到 CGC，已在文档中留下说明，暂不研究适配方式。
- **❌ 不适用**：仅服务于 TaCZ 版本适配，不属于 CGC 迁移范围。

每个功能的详细说明、源码位置与接入判断见 `docs/todo/` 下对应文档。

## 核心网格支持

| 编号 | 功能 | 当前状态 | 简述 |
| --- | --- | --- | --- |
| F01 | [poly_mesh 核心解析与渲染](docs/todo/F01-poly-mesh-core.md) | ✅ 已完成 | 解析基岩模型 `poly_mesh`，以 `IBedrockCube` 接入 `BedrockPart`，承担网格顶点、UV、法线、可见性与子树渲染 |
| F02 | [枪械模型 mesh 接入](docs/todo/F02-gun-mesh-model.md) | ✅ 已完成 | 注册 `mesh` 模型类型，并在未显式指定类型时自动探测 `poly_mesh` |
| F03 | [LOD 模型 mesh 支持](docs/todo/F03-lod-mesh.md) | ✅ 已完成 | 枪械与配件 LOD 模型同样自动探测并加载 `poly_mesh`，保留原 LOD 纹理与 cube-only 回退 |
| F04 | [配件模型 mesh 接入](docs/todo/F04-attachment-mesh-model.md) | ✅ 已完成 | 配件普通模型在创建后挂接 `poly_mesh`，保留 cube-only 模型与瞄具元数据；瞄具模板待 F05 |
| F05 | [瞄具 ocular / division mesh 模板渲染](docs/todo/F05-scope-stencil-mesh.md) | ✅ 已完成 | 在 CGC 瞄具模板 `renderModelPart` 前后衔接 `ocular` / `ocular_ring` / `division` 网格，通过 `renderSubtreeForStencil` 在当前模板状态下发射并刷写缓冲 |
| F06 | [弹药模型 mesh 支持](docs/todo/F06-ammo-mesh-model.md) | ✅ 已完成 | 弹药展示模型、弹药实体模型与药壳模型创建后追加 `poly_mesh` 几何，保留 cube 几何与 display 纹理路径 |
| F07 | [方块模型 mesh 支持](docs/todo/F07-block-mesh-model.md) | ❌ 阻塞 | 方块展示模型支持 `poly_mesh`；CGC 本体已无方块运行时渲染目标 |
| F08 | [附加弹匣动画 mesh 支持](docs/todo/F08-additional-magazine-mesh.md) | ⚠️ 待办 | 换弹时 `additional_magazine` 渲染的弹匣子树包含 `poly_mesh` |
| F09 | [半透明 mesh 分层与批量刷写](docs/todo/F09-translucent-mesh.md) | ⚠️ 待办 | 按骨骼名识别半透明网格，分层渲染并批量提交 translucent 缓冲 |

F01–F06 已知限制：

- 半透明骨骼已识别并标记，但 translucent 分层与批量刷写待 F09，当前半透明网格随正常渲染管线绘制。
- `ocular` / `ocular_ring` / `division` 动态隐藏标志与子树排除尚未接入 CGC 静态烘焙指纹失效，待 F08 / 后续接入时处理。
- F05 在 `_AttachmentModelRender.renderModelPart` 前后挂接：绘制期间暂存普通编译对目标特殊组子树的网格发射，保持 cube 与静态烘焙原样，返回时在当前 GL 模板状态与 CGC 缓冲源上调用 `renderSubtreeForStencil` 发射网格并立即刷写。CGC 1.20.1 基线没有 TaCZ 1.2 的独立 `ScopeLensRenderer` / TSO 延迟绘制，`renderSubtreeInBoneSpace` 与 `computeSubtreeBoundsInBoneSpace` 仍保留给 F17 等后续兼容；`AttachmentModelAR.renderBoth/renderScope/renderSight` 接管模板绘制时不会经过 `renderModelPart`，对应网格需由 AR 兼容处理（F16）。
- 配件 `scope_body` 网格继续随 CGC 原生 `part.render` 路径绘制；`ocular` / `ocular_ring` / `division` 特殊组由 F05 的模板衔接绘制。
- 枪械仅替换默认模型类型（未指定或 `default`）自动探测；显式非默认自定义模型类型保持原样。配件与弹药无模型类型工厂，在 `AttachmentModelObject` / `AmmoModelObject` 创建后追加网格，不替换模型对象。
- 弹药模型（F06）在 CGC `ClientAmmoIndexInstance.resetCache()` 创建模型后追加网格，保留 cube 几何与 display 纹理；GUI 物品图标仍按 CGC 原 slot 贴图路径渲染，3D 模型（含 mesh）用于手部 / 掉落物 / 展示框 / 展示上下文。
- 方块（F07 阻塞）尚未接入；附加弹匣（F08）尚未针对 mesh 子树调用 `renderSubtreeDirect`。
- 三角形补退化四边形、多边形不做通用三角剖分；顶点绕序按多数决校正。

## 渲染基础设施与配置

| 编号 | 功能 | 当前状态 | 简述 |
| --- | --- | --- | --- |
| F10 | [网格 VBO / 烘焙缓存与顶点发射](docs/todo/F10-baked-mesh-cache.md) | ✅ CGC 已内置 | 按光照缓存网格并使用高效顶点路径；CGC 由 `StaticBake` / `BakedMesh` 统一承担 |
| F11 | [光影包 VBO 规避与切换缓存失效](docs/todo/F11-shader-pack-cache.md) | ✅ CGC 已内置 | 光影下避开不兼容的直接 VBO、切换光影时失效缓存 |
| F12 | [GUI / 界面渲染安全](docs/todo/F12-gui-screen-safety.md) | ✅ CGC 已内置 | GUI 与屏幕内嵌模型禁用直接 VBO，避免菜单打开时拖慢世界渲染 |
| F13 | [阴影 pass 跳过 mesh 开关](docs/todo/F13-shadow-pass-toggle.md) | ✅ 已完成 | `renderMeshShadows=false` 时光影阴影 pass 跳过 mesh 发射、cube 阴影保留；阴影 pass 退回即时路径（完整拆分烘焙层待后续） |
| F14 | [周期性渲染统计日志](docs/todo/F14-debug-render-stats.md) | ✅ 已完成 | `debugStats=true` 时每 5 秒输出 `[cgcmmesh-debug]` 统计：普通 / 阴影 pass 的 mesh CPU 顶点与含网格 VBO 绘制次数；AR 计数 F16 前为 0 |
| F15 | [客户端配置与热重载](docs/todo/F15-client-config.md) | ✅ 已完成 | 通过 CGC `IModConfigSpecBuilder` 注册客户端配置与 Forge 自动重载；AR 配置项依赖 F16，暂不注册 |

F13–F15 已知限制：

- F13 仅在光影阴影 pass 内跳过 `poly_mesh` 发射并让 CGC 静态烘焙临时退回即时路径，未拆分 cube / mesh 烘焙缓存；该 pass 内纯 cube 模型同样走即时路径，完整拆分留待后续。
- F14 的 `vboDraws` 统计含网格的烘焙 VBO 绘制次数（CGC cube 与 mesh 共用 VBO），`arMeshDraws` / `arMeshBuilds` 在 F16 前固定为 0；不统计 cube 部分与烘焙 / 上传耗时。
- F15 只注册 `shaders.renderMeshShadows` 与 `debug.debugStats`；上游 `accelerated_rendering.arMode` / `arModeWithShaders` / `arForScopes` 依赖 F16，暂不注册。

## 兼容性与上游适配

| 编号 | 功能 | 当前状态 | 简述 |
| --- | --- | --- | --- |
| F16 | [Accelerated Rendering (AR) 兼容](docs/todo/F16-accelerated-rendering.md) | ❌ 阻塞 | 把 mesh 纳入 AR 网格缓存与渲染层级，支持 `arMode` / `arForScopes` |
| F17 | [TaCZ: Scope Overhaul (TSO) 兼容](docs/todo/F17-tso-compat.md) | ❌ 阻塞 | TSO 延迟绘制 mesh 目镜、保留枪械模板、修正 ocular 几何 |
| F18 | [LRTactical 兼容](docs/todo/F18-lrtactical-compat.md) | ❌ 阻塞 | 为 LRTactical 近战 / 消耗品 / 投掷物模型加载 `poly_mesh` |
| F19 | [TaCZ 1.2 新瞄具镜头 / 热成像 / 渲染接口适配](docs/todo/F19-tacz12-lens-thermal-render.md) | ❌ 不适用 | 面向 TaCZ 1.2 镜头效果、热成像缓冲与新版 render 签名 |
| F20 | [TaCZ 1.2 外部静态 VBO / 展示柜 VBO 旁路](docs/todo/F20-tacz12-static-vbo.md) | ❌ 不适用 | 绕过 TaCZ 1.2 仅含 cube 的外部 VBO 烘焙，恢复常规模型渲染 |
| F21 | [ModernFix late mixin 预加载](docs/todo/F21-modernfix-mixin-preload.md) | ❌ 不适用 | 客户端初始化时预加载 TaCZ 的 `BedrockAttachmentModel` 以避免 Mixin 并发加载崩溃 |

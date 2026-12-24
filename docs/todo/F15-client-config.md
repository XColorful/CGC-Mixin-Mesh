# F15 客户端配置与热重载

## 功能

- 客户端配置文件 `config/taczmeshloader-client.toml`，包含：
  - `accelerated_rendering.arMode`：无光影时 AR 绘制方式，枚举 `MESH` / `OFF`，默认 `MESH`。
  - `accelerated_rendering.arModeWithShaders`：光影包启用时的 AR 绘制方式，枚举 `MESH` / `OFF`，默认 `MESH`；注释提示 `renderMeshShadows=false` 时方安全。
  - `accelerated_rendering.arForScopes`：第一人称 scope/sight 是否也使用 AR，默认 `false`（false 时走旧模板路径，枪本体仍可用 AR）。
  - `shaders.renderMeshShadows`：光影包下网格是否投射阴影，默认 `false`。
  - `debug.debugStats`：是否每 5 秒输出渲染统计到日志，默认 `true`。
- 修改配置文件并保存后由 Forge 自动重载，无需重启；`currentArMode()` 根据 `OculusCompat.isUsingRenderPack()` 选择 `arMode` / `arModeWithShaders`，并记录模式变化日志，便于确认热重载生效。
- 配置读取失败时安全回退到默认值（AR 默认 `MESH`，`arForScopes=false`，`debugStats=false` 等）。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/config/TmlClientConfig.java`：`ArMode` 枚举、`ForgeConfigSpec` 定义、`SPEC`、`skipMeshInThisShadowPass`、`arForScopes`、`debugStats`、`currentArMode`。
- `src/main/java/com/example/taczmeshloader/TacZMeshLoaderMod.java`：客户端环境 `ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TmlClientConfig.SPEC)`。
- 配置行为消费者：`TaczPolyMeshGunModel` / `TaczPolyMeshAttachmentModel` / `PolyMeshModel` / `RenderStats`（分别见 F16、F13、F14）。

## 当前状态

- 上游 0.3.0 已实现；五个配置项均为客户端 FORGE 配置。
- AR 相关三个配置项（`arMode`、`arModeWithShaders`、`arForScopes`）依赖 F16 AR 兼容实现；在 AR 未接入前保留或屏蔽均可，但不应宣称可配置 AR。
- `renderMeshShadows` 与 `debugStats` 可独立接入（分别见 F13、F14）。

## 能否接到 CGC

**结论：非 AR 配置可接入 CGC；AR 配置依赖 F16，部分可接入（待办）。**

依据：

- CGC 的客户端配置体系在 `client/init/ClientModConfig.java`：通过 `CustomGun.getModConfigSpecBuilder()` 获取 `IModConfigSpecBuilder`，由 `RenderConfig` 等类用 `startBuild(路径)` / `addConfig(...)` / `buildAndRegister(ModConfigType.CLIENT)` 注册；`ClientModConfig.Event` 提供 `onLoadingConfig` / `onReloadingConfig`（目前只处理 SERVER/COMMON，CLIENT 分支未处理）；字段存储为 `IModConfigSpec<T>`，枚举/列表有专用重载（`IModConfigSpecBuilder` 注释解释 Forge 写回循环问题）。CGC `RenderConfig` 当前没有任何 mesh 相关配置。
- `forge-compat/src/main/java/dev/xcolorful/customgun/forge/config/ForgeModConfigSpecBuilder.java` 封装 `ForgeConfigSpec.Builder`，`buildAndRegister(ModConfigType)` 使用 `ModLoadingContext.get().registerConfig(type, spec)`；`CustomGun.getModConfigSpecBuilder()` 在平台 Mixin 下每次新建 builder。Addon 可按 CGC 配置接口/写法接入，注册代码应放在 `forge-compat` 的 `forgeclient` 平台侧（跨平台 `core` 不引入平台 import）。
- 枚举配置必须使用 `addConfig(path, Enum)` 重载，否则会出现 CGC 曾修复的 TOML 类型校正循环；默认值与上游一致。AR 三个选项等 F16 具备实现后再启用实际作用，否则仅保留配置会造成“能改但无效”的误导。
- 注意：CGC 的 `RenderConfig` 属于 CGC 本体，不应直接修改 CGC；Addon 应使用自身配置 spec 并遵循 CGC 接口风格。未做运行时验证。

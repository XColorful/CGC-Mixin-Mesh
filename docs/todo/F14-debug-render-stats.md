# F14 周期性渲染统计日志

## 功能

- 客户端配置 `debug.debugStats`（默认 `true`）开启时，每 5 秒向日志输出一次 `[TML Stats] FPS=...`，并分别统计普通 pass 与光影阴影 pass 的：
  - AR 网格绘制/帧（`arMeshDraws`）
  - AR 网格构建次数/5 秒（`arMeshBuilds`）
  - CPU 顶点数/帧（`cpuVertices`）
  - VBO 绘制次数/帧（`vboDraws`）
- `RenderStats` 在 `TickEvent.RenderTickEvent` 的 END 阶段累计帧数并定时打印，打印后清零计数；`pass()` 用 `OculusCompat.isRenderShadow()` 区分 `[0]` 普通与 `[1]` 阴影。
- 各路径在绘制/构建时递增对应计数：VBO 绘制、CPU 顶点发射、AR 网格构建与绘制等。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/render/RenderStats.java`：计数器数组、`pass()`、`onRenderTick`、5 秒日志格式、`reset()`。
- `src/main/java/com/example/taczmeshloader/core/PolyMesh.java`：VBO/CPU 路径计数。
- `src/main/java/com/example/taczmeshloader/compat/ar/PolyMeshAcceleratedRenderer.java` 与 `ARCompat` 链路：AR 构建/绘制计数。
- `src/main/java/com/example/taczmeshloader/TacZMeshLoaderMod.java`：注册 `RenderStats` 到 Forge 事件总线。
- 配置项定义见 `src/main/java/com/example/taczmeshloader/config/TmlClientConfig.java`。

## 当前状态

- 上游 0.3.0 已实现；默认开启（`debugStats = true`），日志前缀 `[TML Stats]`。
- 该统计只覆盖 TML mesh 自身的 AR/VBO/CPU 顶点路径，不统计 cube 部分，也不统计烘焙/上传耗时。
- 配置关闭时 `onRenderTick` 会重置 `lastPrint` 并不再输出日志。

## 能否接到 CGC

**结论：CGC 有性能采集基础设施，但没有对应周期性统计，可接入扩展（待办）。**

依据：

- CGC 已有 `client/util/ClientRenderProfiler.java`：按 F12 手动开始/停止采集，使用 `EventType.RENDER_FRAME_EVENT` 帧边界、探针常量（`BAKE`、`TRAVERSE`、`DRAW`、`FLUSH`、`FUNCTIONAL_NODES` 等）和计数器（`CUBES`、`NODES`、`BAKE_REBUILDS`、`LIGHT_PATCHES` 等），结果写入文件；它不是每 5 秒打印的实时日志，也没有 AR 网格/VBO 专用计数，且当前 `RenderConfig` 没有 `debugStats` 配置。
- CGC 有 `IrisCompat.isRenderShadow()` 可用于区分普通/阴影 pass；也有 `StaticBake` 烘焙计数/探针可复用。
- Addon 可新增客户端配置 `debugStats`（F15），在网格渲染路径累计 mesh 顶点/绘制次数（或扩展 CGC `ClientRenderProfiler` 的探针/计数器），并由客户端 tick 事件周期输出；调试日志前缀按本项目约定使用 `[cgcmmesh-debug]`。不要直接复制 TaCZ `OculusCompat` 调用。
- 注意：若 F16（AR）未实现，AR 相关计数项只能为 0 或暂不提供；初期可先统计 CPU 顶点与烘焙/VBO 绘制次数。未做运行时验证。

[English](#English)

# 客户端配置与渲染统计
> wiki 版本：`0.0.0`.5

本模组提供 Forge 客户端配置 `config/cgcmmesh-client.toml`，修改并保存后由 Forge 自动重载，无需重启游戏。

## 配置项

| 配置路径 | 默认值 | 说明 |
| --- | --- | --- |
| `shaders.renderMeshShadows` | `false` | 光影包启用时 `poly_mesh` 是否投射阴影。为 `false` 时跳过网格阴影，cube 部分仍正常投射阴影；设为 `true` 时网格也会进入阴影 pass |
| `debug.debugStats` | `true` | 是否每 5 秒向日志输出一次网格渲染统计 |

> Accelerated Rendering（AR）相关配置（`accelerated_rendering.arMode`、`arModeWithShaders`、`arForScopes`）依赖尚未实现的 AR 兼容，当前版本不注册这些配置项。

## 渲染统计日志

`debug.debugStats` 开启时，客户端日志每 5 秒输出一条以 `[cgcmmesh-debug]` 开头的统计（`[cgcmmesh-debug] [render-stats] ...`），分别统计普通 pass（`normal[pass=0]`）与光影阴影 pass（`shadow[pass=1]`）：

- `cpuVertices/frame`：`poly_mesh` 在 CPU 路径发射的平均顶点数
- `vboDraws/frame`：包含 `poly_mesh` 的 CGC 静态烘焙 VBO 的平均绘制次数
- `arMeshDraws/frame`、`arMeshBuilds/5s`：AR 网格绘制与构建次数，AR 接入前固定为 `0`

打印后计数清零；关闭 `debugStats` 后停止输出并重置计时器。

## 限制

- 阴影 pass 跳过网格时，CGC 静态烘焙（cube 与 mesh 共用同一 VBO）会整体退回即时渲染路径，cube 阴影保持正常，但该 pass 不再使用静态烘焙 VBO；完整拆分 mesh / cube 烘焙层待后续版本。
- 光影阴影 pass 判定来自 CGC 的光影兼容层；未安装对应光影兼容组件时视为非阴影 pass。
- `vboDraws` 统计的是“含网格的烘焙 VBO 绘制次数”，不是独立的 mesh-only VBO 绘制次数；统计不包含 cube 部分与烘焙/上传耗时。

# English
> wiki version: `0.0.0`.5

This mod provides the Forge client config `config/cgcmmesh-client.toml`. Saving the file reloads it automatically through Forge without restarting the game.

## Options

| Path | Default | Description |
| --- | --- | --- |
| `shaders.renderMeshShadows` | `false` | Whether `poly_mesh` casts shadows while a shader pack is active. When `false`, mesh shadows are skipped while cube parts still cast shadows; when `true`, meshes are included in the shadow pass |
| `debug.debugStats` | `true` | Whether to write mesh rendering statistics to the log every 5 seconds |

> Accelerated Rendering (AR) options (`accelerated_rendering.arMode`, `arModeWithShaders`, `arForScopes`) depend on AR compatibility that is not implemented yet and are not registered in the current version.

## Render statistics log

When `debug.debugStats` is enabled, the client log prints one line prefixed with `[cgcmmesh-debug]` (`[cgcmmesh-debug] [render-stats] ...`) every 5 seconds, separately for the normal pass (`normal[pass=0]`) and the shader shadow pass (`shadow[pass=1]`):

- `cpuVertices/frame`: average number of vertices emitted by `poly_mesh` on the CPU paths
- `vboDraws/frame`: average draw count of CGC static-baked VBOs that contain `poly_mesh`
- `arMeshDraws/frame`, `arMeshBuilds/5s`: AR mesh draw and build counts, fixed to `0` until AR support is added

Counters are reset after printing; disabling `debugStats` stops the output and resets the timer.

## Limitations

- When mesh shadows are skipped, CGC static baking (cube and mesh share one VBO) falls back to the immediate path for the whole shadow pass: cube shadows remain correct, but that pass no longer uses static-baked VBOs. Fully separating mesh / cube bake layers is planned for later.
- Shadow pass detection comes from CGC's shader compatibility layer; without the matching shader compatibility component it is treated as a non-shadow pass.
- `vboDraws` counts draws of baked VBOs that contain mesh geometry, not separate mesh-only VBO draws; cube geometry and bake/upload timings are not included.

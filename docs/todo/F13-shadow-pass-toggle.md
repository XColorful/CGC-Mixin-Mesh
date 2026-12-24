# F13 阴影 pass 跳过 mesh 开关

## 功能

- 客户端配置 `shaders.renderMeshShadows`（默认 `false`）：控制使用光影包时 `poly_mesh` 是否在阴影绘制 pass 中绘制；关闭时 cube 部分仍正常投影，仅跳过 mesh 部分。
- `TmlClientConfig.skipMeshInThisShadowPass()` 在 `renderMeshShadows == false` 且 `RenderStats.pass() == 1` 时返回 true；`PolyMeshModel.renderCutoutOnly` / `renderTranslucentOnly` 开头检查该开关，命中时直接返回。
- `RenderStats.pass()` 通过 TaCZ 的 `OculusCompat.isRenderShadow()` 判断当前是否为光影阴影 pass。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/config/TmlClientConfig.java`：`shaders.renderMeshShadows` 配置、`skipMeshInThisShadowPass()`。
- `src/main/java/com/example/taczmeshloader/render/RenderStats.java`：`pass()` 调用 `com.tacz.guns.compat.oculus.OculusCompat.isRenderShadow()`。
- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`renderCutoutOnly` / `renderTranslucentOnly` 中 `skipMeshInThisShadowPass()` 早退。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java` 等模型传入配置链路见 F15。

## 当前状态

- 上游 0.3.0 已实现；默认不绘制网格阴影。配置热重载由 Forge 自动完成（见 F15）。
- 只跳过 TML 自己的 mesh 层，不跳过模型 cube 部分；因此需要在“模型整体烘焙”时把 mesh 与 cube 区分开。
- `OculusCompat.isRenderShadow()` 由 TaCZ 提供，CGC 需换成 `IrisCompat.isRenderShadow()`。

## 能否接到 CGC

**结论：CGC 可接入，但需要新增配置与网格阴影过滤（待办）。**

依据：

- CGC 已有光影阴影 pass 判定封装：`client/compat/iris/IrisCompat.java` 的 `isRenderShadow()`；当前已在 `BeamRender`、`MuzzleFlashRender`、`ShellRender` 中使用 `if (IrisCompat.isRenderShadow()) return;`，说明该判定可作为网格跳过阴影的接入点。
- CGC `client/config/RenderConfig.java` 与 `ClientModConfig` 没有 `renderMeshShadows` 或类似网格阴影开关；`ModelObject` / `StaticBake` 的渲染路径也没有按阴影 pass 过滤 `poly_mesh` 的逻辑。需要为 Mesh Addon 增加客户端配置（见 F15）并在网格渲染入口按 `IrisCompat.isRenderShadow()` 跳过。
- 关键实现注意：CGC 的 `StaticBake` 将同一模型的 cube 与 cube-like 网格按单层烘焙；如果 `poly_mesh` 直接作为普通 `IBedrockCube` 与 cube 一起烘焙，阴影 pass 跳过 mesh 会连带跳过 cube 阴影，或无法只过滤网格。需要把 mesh 层拆为独立烘焙/绘制层（或为其设置可识别的渲染分组），只跳过 mesh 层；TML 的 `PolyMeshModel` 独立层天然满足这一点。
- 注意：默认值应与上游一致为 `false`；`IrisCompat.isRenderShadow()` 默认实现为 false，需要平台 Mixin/兼容层在光影环境正确注入。未做运行时验证。

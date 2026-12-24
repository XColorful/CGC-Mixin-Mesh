# F16 Accelerated Rendering (AR) 兼容

## 功能

- 当安装 Accelerated Rendering（`acceleratedrendering`）且启用时，将 `poly_mesh` 几何接入 AR 网格缓存与渲染管线：`PolyMeshAcceleratedRenderer` 为每个 `IBufferGraph` 缓存 `IMesh`，`compileForAcceleratedMesh` 逐项写入顶点，通过 `extension.beginTransform` / `mesh.write` / `endTransform` 提交变换、颜色、光照与覆盖层。
- 枪械在 AR 激活时把 mesh 与 cube 放到同一 AR 渲染层级（`renderLayer = -943 + 3`，即 `-940`），并通过 TaCZ AR 的 before/after 回调在绘制前后设置与清理模板测试，避免瞄具镜内映出枪体；覆盖 `renderAccelerated` 在 cube 后追加 mesh，并登记模板处理函数。
- 配件在第一人称 scope 时把镜身 mesh 放到 AR 层级 `-943 + 1`（`-942`），`arForScopes` 为 false 时第一人称 scope/sight 不走 AR，改用旧模板路径；`renderStencilPartMesh` 也在 AR 可用时走加速路径。
- 配置 `arMode` / `arModeWithShaders` 选择 `MESH` 或 `OFF`；`ARCompat` 门面不暴露 AR 类型，未加载 AR 时不加载 `ARCompatImpl`，避免 `NoClassDefFoundError`。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/compat/ar/ARCompat.java`：`MOD_ID = "acceleratedrendering"`、`init()`、`isLoaded`、`isAccelerated(VertexConsumer)`、`createRenderer` / `render` / `invalidate`（参数仅含通用类型）。
- `src/main/java/com/example/taczmeshloader/compat/ar/ARCompatImpl.java`：引用 AR 的 `VertexConsumerExtension`、`IAcceleratedRenderer` 等。
- `src/main/java/com/example/taczmeshloader/compat/ar/PolyMeshAcceleratedRenderer.java`：按 `IBufferGraph` 缓存 `IMesh`，构建时使用 `CoreFeature.createMeshCollector(extension)`、`extension.decorate`、`polyMesh.compileForAcceleratedMesh`、`AcceleratedEntityRenderingFeature.getMeshType()`；`invalidateCache` 清空缓存。
- `src/main/java/com/example/taczmeshloader/core/PolyMesh.java`：`renderAccelerated`、`compileForAcceleratedMesh`、`arHandle`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：`AR_TEST_ENABLED = true`、`renderWithAccelerated`、`renderAccelerated` 重写、`currentScopeUsesStencil`、`drawMeshesForAccelerated`、`setRenderLayer(-943 + 3)`、`setRenderBeforeFunction` / `setRenderAfterFunction`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：`AR_ENABLED = true`、`scopeArBlocked`、`renderAttachmentWithAccelerated`（`setRenderLayer(-943 + 1)`）、`renderStencilPartMesh` 中 AR 判断。
- `src/main/java/com/example/taczmeshloader/tacz/TaczMeshyIntegration.java`：客户端 setup 调用 `ARCompat::init`；非 AR 路径前会临时 `ARCompat.disableAcceleration()` 后恢复。

## 当前状态

- 上游 0.3.0 已实现，属于可选兼容：AR 未安装时门面降级，不加载 AR 类。
- AR 与瞄具模板/配件的协调依赖 TaCZ 自身 AR 门面（`com.tacz.guns.compat.ar.ARCompat` 的 `shouldAccelerate`、`disableAcceleration`、`resetAcceleration`、`setRenderLayer`、`setRenderBeforeFunction`、`setRenderAfterFunction`、`resetRenderLayer` 等），并直接引用 `com.github.argon4w.acceleratedrendering.*` 类型。
- 上游注释记录了历史上 AR 层级与模板/动画冲突，最终采用把 mesh 纳入同一 AR 层级、复用 TaCZ 的层级前后回调的方式；该方案强绑定 TaCZ 渲染入口与 AR API 版本。

## 能否接到 CGC

**结论：无法直接接入 CGC（阻塞）。**

依据：

- CGC 本体的 AR 支持只有空壳：`client/compat/ar/ARCompat.java` 仅定义空的 `setRenderingLevel()` / `resetRenderingLevel()` 注入点；`GunModelAR.render(...)`、`AttachmentModelAR.renderBoth/renderScope/renderSight(...)`、`BeamRenderAR.render(...)` 均直接返回 `false`；`ClientModCompat.onBuiltinCompatLoaded` 仅有 debug 日志。CGC 构建中没有 Accelerated Rendering 依赖，也没有可用的 AR 网格缓存、渲染层级或模板回调 API。
- CGC 文档 `docs/wiki/developer/Mod compat framework.md` 明确将“加速渲染”标为 ❌：没有 1.21.4-26.1.2 及 26.2+（延迟渲染）实现，现有钩子类沿用 TaCZ 兼容写法，且“优化不覆盖 CGC 渲染场景”。
- TML 的 AR 集成强依赖 TaCZ 1.2 的 `com.tacz.guns.compat.ar.ARCompat` 与 `BedrockGunModel.renderAccelerated` 等入口；CGC 使用独立的 `GunModelObject` / `_GunModelRender` / `AttachmentModelObject` / `_AttachmentModelRender`，没有可挂接的 AR 层级调度。需要 CGC 自身先实现 AR 兼容（或提供等价 AR API）后，Mesh 才能按 F16 思路接入；当前无法只靠 Addon 完成。
- 因此 `F15` 中的 `arMode` / `arModeWithShaders` / `arForScopes` 也失去实际意义；阻塞解除前不应宣称支持 AR 配置。

# F17 TaCZ: Scope Overhaul (TSO) 兼容

## 功能

- 当安装 TSO（`taczso`）时，解决 mesh 瞄具在 TSO 下的三类问题：
  - 光影延迟绘制：TSO 的 `PipLensRenderer.makeDeferredMeshWriter` 只重放 cube，TML 包装其 Runnable，在延迟写入期间让 mesh 的 ocular/division 也通过“不可见包围 cube”发射。
  - 模板保留：mesh 枪在 TaCZ `BedrockGunModel.render` 末尾请求保留模板缓冲，阻止 TaCZ 提前禁用/清空模板，避免重复绘制整个瞄具导致 TSO 镜头效果叠加、瞄具晃动；mesh 绘制完后由 TML 自行清理。
  - ocular 几何修正：TSO 通过 `computeOcularGeometry` 根据 ocular 下的 cube 范围计算镜头形状；TML 对旋转过的 ocular/父骨骼使用向屏幕投影的包围盒计算覆盖结果，并登记修正过的 ocular。
- 为 mesh 骨头补充与网格同范围的不可见 `TsoMeshBoundsCube`（继承 TaCZ `BedrockCubeBox`），普通渲染时不发射任何顶点，只在 TSO 延迟写入期间发射对应 mesh 子树。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/compat/tso/TsoCompat.java`：`MOD_ID = "taczso"`、`isLoaded()`、`deferredWriterDepth` / `wrapDeferredWriter`、`beginKeepGunStencil` / `endKeepGunStencil` / `shouldKeepGunStencil` / `markGunStencilClearSkipped`、`registerOcular` 弱集合、`correctOcularGeometry`（反射构造 10 参数几何对象，基于 cube 在姿态空间中的范围投影到屏幕）、`isInDeferredWriter`。
- `src/main/java/com/example/taczmeshloader/compat/tso/TsoMeshBoundsCube.java`：继承 `com.tacz.guns.client.model.bedrock.BedrockCubeBox`；`compile` 仅在 `isInDeferredWriter()` 时调用 `owner.renderTsoDeferredMesh`。
- `src/main/java/com/example/taczmeshloader/mixin/tso/BedrockGunModelStencilMixin.java`：`@Redirect` TaCZ `BedrockGunModel.render` 的 `disableItemEntityStencilTest`、`clearStencil`、`clear`，在 `shouldKeepGunStencil()` 时保留模板，`require = 0`。
- `src/main/java/com/example/taczmeshloader/mixin/tso/TsoPipLensRendererMixin.java`：`@Pseudo` Mixin `com.raiiiden.taczso.PipLensRenderer`；包装 `makeDeferredMeshWriter` 返回值；拦截 `computeOcularGeometry` 返回值。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshAttachmentModel.java`：`loadPolyMesh` 中若 TSO 已加载则 `installTsoMeshBoundsCubes()`、`registerOcular`；`captureLensMeshBounds` / `renderTsoDeferredMesh` 配合；`TaczPolyMeshGunModel` 使用 `TsoCompat.beginKeepGunStencil` / `endKeepGunStencil` 决定是否重画瞄具。

## 当前状态

- 上游 0.3.0 已实现；仅在 `ModList.isLoaded("taczso")` 时启用相关行为，TSO 未安装时不影响普通渲染。
- 实现强绑定 TaCZ 的 `BedrockGunModel`、`BedrockPart`、`BedrockCubeBox`、`RenderHelper` 与 TSO 的 `com.raiiiden.taczso.PipLensRenderer` 类（含反射）。
- `@Pseudo` Mixin 的 `require = 0` 表明 TSO 更新导致方法消失时只失去修正，不崩溃。

## 能否接到 CGC

**结论：无法直接接入 CGC（阻塞）。**

依据：

- CGC 没有 TSO 兼容：源码中不存在 `taczso` / `com.raiiiden.taczso` 相关类或依赖；CGC 模组 ID 为 `customgun`（`CustomGun.MOD_ID`），类包为 `dev.xcolorful.customgun`，而 TSO 目标为 TaCZ（`com.tacz.guns.*`）与 `tacz` 模组生态。TML 的 TSO Mixin 目标是 `com.raiiiden.taczso.PipLensRenderer` 与 `com.tacz.guns.client.model.BedrockGunModel`，在 CGC 环境不会命中有效类。
- TSO 的镜头几何计算依赖 TaCZ `BedrockPart` / `BedrockCubeBox` 结构与 `computeOcularGeometry`；CGC 有自己的 `client/model/bedrock/BedrockPart.java`、`client/model/_AttachmentModelRender.java` 与模板实现（`GL_INVERT` 圆形遮罩、`ClientRenderHelper.GL` 模板封装），但没有 TSO 适配钩子，也没有 TSO 对 CGC 模组的支持。
- CGC 模板保留/清理由自身 `_GunModelRender` / `_AttachmentModelRender` 控制（如第一人称结束后 `disableItemEntityStencilTest` 与 `_clearStencilBuffer`），与 TaCZ 的清理位置不同，无法直接套用 `BedrockGunModelStencilMixin`。需要 TSO 先支持 CGC 或在 CGC 中实现对应兼容层；当前标记阻塞。

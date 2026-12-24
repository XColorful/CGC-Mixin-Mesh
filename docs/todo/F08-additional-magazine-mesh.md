# F08 附加弹匣动画 mesh 支持

## 功能

- 换弹动画期间，`additional_magazine` 节点（`MAG_ADDITIONAL`）会额外渲染 `magazine`（`MAG_NORMAL`）或自身的副本；TML 让这些副本中的 `poly_mesh` 骨骼也能被绘制。
- 普通渲染路径排除 `additional_magazine` 子树，避免与动画功能渲染器重复绘制；功能渲染器在原 cube 绘制之后追加 `MAG_NORMAL` / `MAG_ADDITIONAL` 子树的网格。
- 动画监听器在 `MAG_ADDITIONAL` 可见时同步解除排除并控制 mesh 绘制，动画重置后恢复隐藏。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：`loadPolyMesh` 缓存 `cachedHasMagMesh` / `cachedHasAdditionalMagMesh`；`applyAdditionalMagazineMeshHook` 包装 `FunctionalBedrockPart.functionalRenderer`；`renderMagazineMesh` 在 `bp.visible` 时调用 `renderSubtreeDirect`；`supplyListeners` 包装 `ModelAdditionalMagazineListener`；`cleanAnimationTransform` 与 `render` 中 `setExcludeSubtree` / `clearExcludeSubtree`。
- `src/main/java/com/example/taczmeshloader/core/PolyMeshModel.java`：`setExcludeSubtree` / `addExcludeSubtree` / `clearExcludeSubtree`、`renderSubtreeDirect`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java` 内部 `MeshAdditionalMagazineListener`：委托原监听器并同步 `PolyMeshModel` 排除状态。

## 当前状态

- 上游 0.3.0 已实现；依赖 TaCZ 的 `FunctionalBedrockPart`、`ModelAdditionalMagazineListener`、`GunModelConstant.MAG_NORMAL_NODE` / `MAG_ADDITIONAL_NODE`。
- 只有模型网格在 `MAG_NORMAL` 或 `MAG_ADDITIONAL` 子树中存在时才安装功能渲染器 hook；`additional_magazine` 本身不可见时不绘制 mesh。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 已有同类附加弹匣链路：`client/model/GunModelObject.java` 持有 `magazineNode` / `additionalMagazineNode`，`cleanAnimationTransform` 重置可见性；`client/model/_GunLoader.java` 的 `constructMagazineNode` / `constructFunctionalRenderer` 为 `MAG_ADDITIONAL` 设置 `renderAdditionalMagazine` 功能渲染器，且 `constructFunctionalRenderer` 内会编译并绘制 `MAG_ADDITIONAL` 自身及 `magazineNode` 的 cube 与子树；`supplyListeners` 对 `MAG_ADDITIONAL` 返回 `ModelAdditionalMagazineListener`（`client/animation/listener/model/ModelAdditionalMagazineListener.java` 将 `additionalMagazineNode.visible` 置 true）。
- CGC 有 `client/model/bedrock/FunctionalBedrockPart.java`：允许替换 `functionalRenderer`，`renderStatus` 会在功能回调直接发射几何时调用 `tracker.markImmediate(this)`，将节点整棵子树标为即时绘制；`ModelObject` 的烘焙/即时路径都经过该状态段。因此可通过包装 `MAG_ADDITIONAL` 的 `functionalRenderer`（或扩展 `IModelComponentRenderer`）在原始渲染器后追加网格发射。
- 若 `poly_mesh` 作为 `IBedrockCube` 挂在 `BedrockPart.cubes`（F01），CGC 现有 `renderAdditionalMagazine` 里的 `bedrockPart.compile(...)` 与 `magazineNode.compile(...)` 会自然包含网格；需要重点验证普通 `ModelObject` 路径与附加弹匣功能渲染器之间是否重复绘制，以及 `magazineNode` / `additionalMagazineNode` 的可见性时序。TML 的 `setExcludeSubtree` / `MeshAdditionalMagazineListener` 可用于对照，但 CGC 的 `FunctionalBedrockPart` 渲染替换语义不同，不能直接照搬。
- CGC 的 `GunModelObject.render` 走 `_GunModelRender`，不重写 TaCZ `BedrockGunModel.render`；功能渲染器接口是 CGC 的 `IModelComponentRenderer`，不是 TaCZ `IFunctionalRenderer`。未做运行时验证。

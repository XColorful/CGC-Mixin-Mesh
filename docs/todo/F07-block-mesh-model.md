# F07 方块模型 mesh 支持

## 功能

- 为 TaCZ 方块展示模型（例如枪械工作台等 `BlockDisplay` 模型）加载 `poly_mesh`：`ClientBlockIndex.checkModel` 末尾按 `geo_models/<path>.json` 探测并构造 `TaczPolyMeshBlockModel`。
- 保留原 `BedrockModel` 的 cube 渲染，再追加 mesh 层；同样按 cutout / translucent 分层，并在图标上下文与 Screen 渲染中禁用 VBO / 光照层切换。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshBlockModel.java`：继承 `BedrockModel`；`loadPolyMesh(ResourceLocation, ResourceLocation)`；重写 10 参数 `render(...)` 与 `renderPolyMeshLayer`。
- `src/main/java/com/example/taczmeshloader/mixin/ClientBlockIndexMixin.java`：在 `ClientBlockIndex.checkModel` TAIL 探测、构造并反射替换 `model` 字段。
- 共享的 `GeoMeshProbe.java`、`ScreenRenderTracker.java`、`ShaderStateTracker.java` 分别见 F02、F12、F11。

## 当前状态

- 上游 0.3.0 已实现；仅替换实际含 `poly_mesh` 的方块模型，无网格时保留 TaCZ 模型。
- 实现依附 TaCZ `ClientBlockIndex` / `BedrockModel` 以及方块展示模型的运行路径；TML 本身不注册方块或方块实体，只替换 TaCZ 模型索引中的模型对象。

## 能否接到 CGC

**结论：无法直接接入 CGC（阻塞）。**

依据：

- CGC 数据层仍保留方块索引/展示模型解析：`core/resource/data/index/BlockIndex.java`、`client/resource/assets/display/BlockDisplay.java`、`client/resource/instance/data/ClientBlockIndexInstance.java`（内部通过 `ModelObject.fromPojo(bedrockModel)` 创建 `blockModelInstance`），并通过 `ClientResourceApi.getClientBlockIndexInstance` / `getAllClientBlockIndexInstance` 暴露。
- 但 CGC `core1.20.1` 已把方块内容拆出本体：`core/src/main/java/dev/xcolorful/customgun/core/gui/GunSmithTableMenu.java` 与 `core/src/main/java/dev/xcolorful/customgun/client/gui/screen/GunSmithTableScreen.java` 仅为空的 `@Deprecated(forRemoval = true)` 类，注释写明“Block相关内容拆到单独的模组”；`core/src/main/java/dev/xcolorful/customgun/core/init/registry/ModBlocks.java` 只有 `BULLET_IGNORE_BLOCKS` 标签，没有方块/方块实体/方块实体渲染器注册。
- 在 CGC 源码中未找到消费 `ClientBlockIndexInstance.getBlockModelInstance()` 的运行时渲染器；`ClientBlockIndexInstance` 目前只是被构建/暴露的数据对象，无法像 TaCZ 枪械工作台那样确定模型渲染调用点并做实机验证。
- 若后续由独立方块扩展模组消费 `ClientBlockIndexInstance` 或实现方块实体渲染，可再评估通过 CGC 模型载入层（F01）自动获得 `poly_mesh` 支持；当前 CGC 本体范围内没有接入目标，故标记为阻塞。

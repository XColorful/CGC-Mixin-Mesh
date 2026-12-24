# F02 枪械模型 mesh 接入

## 功能

- 通过 `GunModelTypeManager.registerModelType("mesh", ...)` 注册 TML 枪械模型类型；display JSON 指定 `"model_type": "mesh"` 时由 TML 模型类加载。
- 未显式指定类型时自动探测模型 JSON 是否含 `"poly_mesh"`：仅替换 TaCZ 默认的 `BedrockGunModel`，不替换其他 addon 注册的自定义模型类型；无网格或解析失败时保留原模型。
- 在 `GunDisplayInstance.checkTextureAndModel` 末尾加载 `geo_models/<model path>.json` 的原始 JSON，构建 `PolyMeshModel`；保留原有 cube 几何以支持 cube + mesh 混合模型。
- TML 枪械模型覆盖最终 11 参数 `render`，处理纹理缓存、GUI / 热成像缓冲判断、瞄具模板渲染、半透明拆分与缓冲刷写；`TaczMeshyIntegration` 在客户端 setup 注册模型类型与 AR 初始化。

## TaCZ Mesh Loader 源码

- `src/main/java/com/example/taczmeshloader/tacz/TaczPolyMeshGunModel.java`：继承 `BedrockGunModel`；`register()` 注册 `"mesh"`；`loadPolyMesh(ResourceLocation)`；`render(...)` 11 参数重载；`hasPolyMesh` / `hasMeshData`；`setOverrideTexture`。
- `src/main/java/com/example/taczmeshloader/tacz/TaczMeshyIntegration.java`：`onClientSetup` 调用 `TaczPolyMeshGunModel::register`、`ARCompat::init`、`preloadLateMixinTargets`。
- `src/main/java/com/example/taczmeshloader/mixin/GunDisplayInstanceMixin.java`：`checkTextureAndModel` TAIL 显式类型与自动探测替换逻辑。
- `src/main/java/com/example/taczmeshloader/tacz/GeoMeshProbe.java`：读取资源文件文本并检查 `"poly_mesh"` 字符串。

## 当前状态

- 上游 0.3.0 已实现；自动探测只针对 `gunModel.getClass() == BedrockGunModel.class`，且在 `hasMeshData()` 为 true 后才替换。
- Javadoc 示例与日志写的是 `"model_type": "meshy"`，但实际注册名与代码分支使用的是 `"mesh"`；迁移时以 `"mesh"` 为准，并建议消除该不一致。
- `setOverrideTexture` 存在但当前上游调用路径未使用（LOD 通过保留原 `lodModel` 纹理实现）。

## 能否接到 CGC

**结论：CGC 具备对应结构，可接入（待办）。**

依据：

- CGC 有模型类型注册体系：`client/api/model/gun/GunModelType.java` 定义 `DEFAULT` 并提供 `registerGunModelType(IGunModelType)`；`IGunModelType.create(BedrockModel)` 返回 `@Nullable GunModelObject`。display 解析使用 `GunDisplayTag.GUN_MODEL_TYPE = "gun_model_type"` 与旧键 `GUN_MODEL_TYPE_OLD1 = "model_type"`（`GunDisplay.java`），未知类型 `fromString` 返回 null 后在 `GunDisplayInstance.resetCache` 回退到 `GunModelType.DEFAULT`。因此 Addon 可注册自己的 `mesh` 模型类型，并让显式 `"model_type": "mesh"` 生效。
- `client/resource/instance/assets/GunDisplayInstance.java` 在 `resetCache()` 中直接通过 `gunModelType.create(bedrockModel)` 创建 `gunModel` 与 `gunModelLod`，模型数据来自 `ClientResourceApi.getBedrockModel(modelLocation)`；当前没有自动探测 `poly_mesh` 的逻辑。可通过 Mixin `GunDisplayInstance` 或替换 `IGunModelType` 工厂接入判定，原始 JSON 可从资源管理器读取（与 `GeoMeshProbe` 同类做法），或直接在 CGC 模型载入层支持 `poly_mesh` 后让所有枪械类型自动获得网格能力（见 F01）。
- CGC 的 `GunItemRenderer.renderByItem` / `AnimateGeoItemRenderer` / `GunModelObject.render` 是独立渲染链路，不依赖 TaCZ 的 `BedrockGunModel` 11 参数 render；接入时需按 CGC 的 `ModelObject` / `StaticBake` 路径实现，而非移植 `TaczPolyMeshGunModel` 的 TaCZ 重载签名。
- 注意：CGC `GunModelType.DEFAULT` 直接创建 `GunModelObject`；若仅替换 `GunDisplayInstance` 字段为自定义 `GunModelObject`，仍需确保动画控制器、配件委托、附加弹匣等按 CGC `GunModelObject` 流程初始化。

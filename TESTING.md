# 测试清单（TESTING）

> 本文件只列出**你可以手动在游戏中验证**的项目；日志、Mixin 注入、编译结果等由 Agent 检查，不列在这里。
> 条目格式：`- [ ]` 待测试，`- [!]` 未通过（在条目下补充现象）。
> 根目录清单分为两节：`## 当前测试` 记录当前分支新增功能的待测试项；`## 堆积测试` 记录早期分支累积且尚未测试的项目，并保留来源分支标签与记录链接。
> 测试通过（`[x]`）后条目会移出本文件并归档到对应分支记录文档；分支提交记录、已知限制与 PR 进度见 `docs/branchs/feature/core-mesh-support.md`。
> 当前分支尚未做任何运行时验证。

## 当前测试

> 当前分支：`feature/core-mesh-support`（分支记录：[docs/branchs/feature/core-mesh-support.md](docs/branchs/feature/core-mesh-support.md)）。
> 构建产物：`forge-compat/build/libs/cgcmmesh-0.0.0-forge-1.20.1.jar`（需安装重混淆后的 jar）。
> 测试前准备：准备一个含 `poly_mesh` 的枪械模型 JSON，放在枪包的 `cgc_models/<path>.json` 或 `geo_models/<path>.json`，并让对应枪械 display JSON 的 `model_location` / `model` 指向同一个 `<namespace>:<path>`。

### F01 poly_mesh 核心解析与渲染（`c5ff3b6`）

- [ ] 含 `poly_mesh` 的枪械模型进入游戏后能正常渲染网格：顶点位于对应骨骼 pivot 附近，朝向正确（X 不镜像、Y 上下方向正确、贴图 V 方向正确），无整体错位
- [ ] `normalized_uvs: true` 与 `false`（使用 `description.texture_width` / `texture_height`）两种模型贴图位置均正确
- [ ] 平面法线与绕序：模型外表面不会被 `entityCutout` 背面剔除，受光面明暗正常、无整面全黑或法线反向
- [ ] 骨骼带 `_illuminated` 后缀时，其自身及子骨骼上的 `poly_mesh` 满亮显示；普通骨骼受世界光照影响
- [ ] 同一骨骼或同一模型中同时存在 `cubes` 与 `poly_mesh` 时，方块与网格同时显示、不重复绘制
- [ ] 网格随骨骼动画（旋转 / 位移 / 缩放）正确运动，第一人称、第三人称、掉落物与展示框渲染位置一致
- [ ] 骨骼名含 `translucent` 的网格可正常加载不崩溃（当前随普通渲染管线绘制，分层渲染待 F09）

### F02 枪械模型 mesh 接入（`104cc76`）

- [ ] 在枪械 display JSON 中显式设置 `"gun_model_type": "mesh"`（或旧键 `"model_type": "mesh"`）后，模型通过 `MeshGunModelObject` 加载并显示 `poly_mesh`
- [ ] 不设置模型类型时，若模型 JSON 含 `poly_mesh` 会自动替换默认模型；客户端日志出现 `[cgcmmesh] Registered gun model type 'mesh'` 与 `[cgcmmesh] Loaded poly_mesh gun model '<namespace>:<path>'`
- [ ] 场景中无 `poly_mesh` 的普通方块枪械行为与 CGC 原版一致，不出现额外日志报错或模型重建问题
- [ ] 模型 JSON 含 `"poly_mesh"` 但内容损坏 / 解析失败时，保留原方块模型正常显示，日志出现 `[cgcmmesh] Failed to load poly_mesh from ...`，游戏不崩溃
- [ ] 若安装注册了其他自定义枪械模型类型的扩展模组，其模型类型未被自动探测替换
- [ ] 含 `poly_mesh` 的枪械在枪械动画、配件（瞄具 / 激光 / 握把 / 弹匣）、开镜定位组、枪口火焰与抛壳流程中工作正常（LOD 模型暂不支持 mesh，见 F03）
- [ ] 执行 `/cgc reload_client` 或资源重载后网格枪械重新加载正常，无重复网格、无解析异常或 Mixin 报错
- [ ] 专用服务端与客户端同时安装本模组可正常启动与进服，服务端无客户端 Mixin / 客户端类加载错误

## 堆积测试

暂无。

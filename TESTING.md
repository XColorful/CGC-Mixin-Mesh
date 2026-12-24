# 测试清单（TESTING）

> 本文件只列出**你可以手动在游戏中验证**的项目；日志、Mixin 注入、编译结果等由 Agent 检查，不列在这里。
> 条目格式：`- [ ]` 待测试，`- [!]` 未通过（在条目下补充现象）。
> 根目录清单分为两节：`## 当前测试` 记录当前分支新增功能的待测试项；`## 堆积测试` 记录早期分支累积且尚未测试的项目，并保留来源分支标签与记录链接。
> 测试通过（`[x]`）后条目会移出本文件并归档到对应分支记录文档；当前分支提交记录、已知限制与 PR 进度见 `docs/branchs/feature/magazine-and-translucent-mesh.md`。
> 当前分支尚未做任何运行时验证。

## 当前测试

> 当前分支：`feature/magazine-and-translucent-mesh`（分支记录：[docs/branchs/feature/magazine-and-translucent-mesh.md](docs/branchs/feature/magazine-and-translucent-mesh.md)）。
> 构建产物：`forge-compat/build/libs/cgcmmesh-0.0.0-forge-1.20.1.jar`（需安装重混淆后的 jar）。
> 测试前准备：
> - 至少准备一个含 `poly_mesh` 的枪械模型（cube-only 模型作为对照）；F08 需要带 `additional_magazine` 换弹动画且 `additional_magazine` / `magazine` 子树含 `poly_mesh` 的枪械；F09 需要骨骼名包含 `translucent` 的 `poly_mesh` 模型（如半透明镜片 / 枪身部件）与含半透明瞄具部件（`ocular` / `ocular_ring` / `division` / `scope_body`）的配件。
> - 光影、半透明批量刷写相关测试需要安装光影兼容组件并按说明启用光影包。

### F08 附加弹匣动画 mesh 支持（`3b34bef`）

- [ ] 换弹动画播放过程中 `additional_magazine` 可见时，`additional_magazine` 子树与 `magazine` 副本的 cube 与 `poly_mesh` 同时按附加弹匣动画姿态 / 位移 / 旋转正确显示，位置与 cube 重合，无重复绘制、闪烁或网格缺失
- [ ] `additional_magazine` 子树自带 `poly_mesh`（含 mesh-only 与 cube+mesh）时显示正常；仅 `magazine` 子树含 `poly_mesh` 时副本显示正常；两者都不含 `poly_mesh` 时保持 CGC 原 cube 换弹动画
- [ ] 换弹动画结束后 `additional_magazine` 隐藏，其 `poly_mesh` 不再显示；连续多次换弹 / 中断换弹 / 切换枪械后仍正常，无残留网格
- [ ] 第一人称、第三人称、展示框 / 掉落物渲染中换弹（或强制播放换弹动画）时网格副本位置一致，随动画正确运动；真弹匣（`magazine`）本体在换弹期间仍正常显示
- [ ] 含 `poly_mesh` 的附加弹匣在光影开启且 `renderMeshShadows=false/true` 下正常显示，无阴影相关报错

### F09 半透明 mesh 分层与批量刷写（`46f1b31`）

- [ ] 骨骼名包含 `translucent`（不区分大小写）的 `poly_mesh`（半透明纹理）以半透明混合显示，可透出后方物体，不再以 cutout 管线绘制成硬边或完全不透明；同模型普通不透明 `poly_mesh` 与 cube 仍保持 cutout / 不透明显示
- [ ] 含半透明网格的枪械 / 配件 / 弹药在手持、掉落物、展示框、展示上下文正常显示；先绘制不透明部分再绘制半透明部分，无明显闪烁或被不透明部分错误遮挡
- [ ] 第一人称瞄具含半透明 `ocular` / `ocular_ring` / `division` / `scope_body` 网格时，模板遮罩与半透明网格层均在模板测试生效期间立即显示，退出瞄具 / 反复开镜无模板残留或半透明网格延迟 / 错位
- [ ] 光影环境（Iris / Oculus）下含半透明网格的模型正常显示，颜色与 blending 与 CGC 原半透明效果接近，无缺失、白屏或缓冲错乱
- [ ] 世界内多个含同一贴图的半透明网格模型（掉落物 / 展示框）显示正常，半透明缓冲按贴图批量刷写，无残影、闪屏或模型消失
- [ ] 半透明网格模型 / cube-only 模型正常加载与 `/cgc reload_client` 重载后显示正常，无解析异常或 Mixin 报错
- [ ] 含半透明网格的附加弹匣（`additional_magazine` / `magazine` 副本）换弹动画中，其自身与副本的半透明部分都按附加弹匣姿态显示，动画结束隐藏

## 堆积测试

### feature/render-config-and-stats（记录：[docs/branchs/feature/render-config-and-stats.md](docs/branchs/feature/render-config-and-stats.md)）

#### F15 客户端配置与热重载（`075db7b`）

- [ ] 首次启动后生成 `config/cgcmmesh-client.toml`，包含 `[shaders]` 的 `renderMeshShadows = false` 与 `[debug]` 的 `debugStats = true`；文件不含 `accelerated_rendering` 配置段
- [ ] 保留上述默认配置进入游戏：光影下网格不投射阴影，日志约每 5 秒出现 `[cgcmmesh-debug] [render-stats] ...`；将 `debugStats` 改为 `false` 并保存（不重启），日志不再出现该统计；改回 `true` 保存后约 5 秒恢复输出
- [ ] 将配置文件改为非法内容（如布尔项写入非布尔值）或删除配置文件后重启：游戏不崩溃，配置读取失败时按默认值回退（`renderMeshShadows=false`、`debugStats` 关闭统计），无配置相关异常刷屏

#### F13 阴影 pass 跳过 mesh 开关（`e23e47d`）

- [ ] 光影开启、`renderMeshShadows=false`（默认）时，含 `poly_mesh` 的枪械 / 配件 / 弹药在实体与展示框阴影中仅 cube 部分投射阴影，mesh 不投射阴影，无异常阴影尖刺或网格残影；纯 cube 模型的阴影与 CGC 原版一致
- [ ] `renderMeshShadows=false` 时在光影下移动 / 切换多个含网格模型：cube 阴影正常且稳定，无闪烁、缺面；阴影 pass 全部模型退回即时路径属于已知性能限制，确认没有明显报错
- [ ] 光影下将 `renderMeshShadows` 改为 `true` 并保存热重载：mesh 恢复投射阴影；改回 `false` 保存后再次跳过 mesh 阴影
- [ ] 无光影或未安装光影兼容组件时，含网格模型的渲染与阴影行为与改动前一致，未出现网格消失或异常

#### F14 周期性渲染统计日志（`fbbb094`）

- [ ] `debugStats=true`（默认）时客户端日志约每 5 秒出现 `[cgcmmesh-debug] [render-stats] FPS=... | normal[pass=0]: cpuVertices/frame=... vboDraws/frame=... arMeshDraws/frame=0 arMeshBuilds/5s=0 | shadow[pass=1]: ...`；静态展示含网格模型时 normal 的 `vboDraws` 大于 0，第一人称 / 即时路径的 `cpuVertices` 增加；`arMeshDraws` 与 `arMeshBuilds` 始终为 `0`
- [ ] 光影开启且 `renderMeshShadows=false` 时 shadow（`pass=1`）的 mesh `cpuVertices` / `vboDraws` 为 `0`；将 `renderMeshShadows` 改为 `true` 后 shadow pass 出现非零计数
- [ ] `debugStats=false` 保存热重载后不再输出 `[cgcmmesh-debug]` 日志；重新开启后约每 5 秒恢复输出，且计数从零重新开始（不包含关闭期间累计值）


### feature/scope-and-ammo-mesh（记录：[docs/branchs/feature/scope-and-ammo-mesh.md](docs/branchs/feature/scope-and-ammo-mesh.md)）

#### F05 瞄具 ocular / division mesh 模板渲染（`af58342`）

- [ ] 含 `poly_mesh` 的 `ocular` / `ocular_scope` / `ocular_sight` 骨骼配件，第一人称开镜 / 机瞄模板遮罩正常：目镜区域写入模板、镜身按模板孔裁剪、目镜遮罩与圆形孔不黑屏、网格目镜不缺失、不重复绘制
- [ ] 含 `poly_mesh` 的 `division` 骨骼配件，第一人称开镜与机瞄显示网格准心：开镜时准心位于圆形目镜孔内并随模板测试正确遮挡，机瞄准心按 CGC 原准心深度/模板逻辑显示
- [ ] 含 `poly_mesh` 的 `ocular_ring` 骨骼配件，第一人称开镜 / 机瞄与第三人称 / 手持 / 展示框显示网格目镜环，位置随骨骼动画与瞄具正确
- [ ] 瞄具同时含 cube 与 poly_mesh 的 `ocular` / `ocular_ring` / `division` / `scope_body` 时，cube 与网格均正常显示且只绘制一次，无重复闪烁、异常遮挡或 Z-fighting；纯 cube 瞄具行为与 CGC 原版一致
- [ ] 第一人称 scope / sight 下枪身与其他配件主体正常；无 `ocular` / `ocular_ring` / `division` 网格的普通配件与机瞄网格行为不受影响
- [ ] 退出第一人称（第三人称 / 展示框 / 手持）后，`ocular` / `ocular_ring` / `division` 网格不被错误裁剪或残留模板遮罩；反复开镜 / 关镜无模板残留
- [ ] 配件模型含 `poly_mesh` 但损坏 / 解析失败时保持 cube-only 模型，瞄具模板不缺失、不崩溃
- [ ] 光影包环境下网格瞄具的第一人称模板遮罩与准心表现与 CGC 原 cube 瞄具一致（若测试环境安装光影包）

#### F06 弹药模型 mesh 支持（`f4ee379`）

- [ ] 弹药物品 display `model` 指向含 `poly_mesh` 的模型：手持（第一人称）、掉落物（GROUND）、展示框（FIXED）/ 展示（HEAD、NONE）显示网格子弹模型，贴图使用 display 的 `texture_location`；GUI 物品图标仍按 CGC 原 slot 贴图显示
- [ ] 弹药实体 `ammo_entity_display.model` 指向含 `poly_mesh` 的模型：飞行中的子弹实体显示网格模型并使用 `ammo_entity_display` 贴图，飞行 / 消失正常
- [ ] 药壳 `shell_display.model` 指向含 `poly_mesh` 的模型：开火抛壳显示网格药壳，贴图、位置与抛壳运动轨迹与原 cube 药壳一致
- [ ] 上述三类模型不含 `poly_mesh` 时保持 CGC 原 cube 模型行为，无额外日志报错
- [ ] 上述模型 JSON 含 `poly_mesh` 但损坏 / 解析失败时保留原 cube 模型正常显示，日志出现 `[cgcmmesh] Failed to load poly_mesh from ...`，不崩溃
- [ ] 加载含网格的三类模型时，客户端日志分别出现 `[cgcmmesh] Loaded poly_mesh ammo model '<路径>'`、`[cgcmmesh] Loaded poly_mesh ammo entity model '<路径>'`、`[cgcmmesh] Loaded poly_mesh ammo shell model '<路径>'`
- [ ] 弹药模型同时含 cube 与 `poly_mesh` 时两者同时正确显示；骨骼名带 `_illuminated` 的网格满亮显示
- [ ] 执行 `/cgc reload_client` 或资源重载后，三类弹药网格重新加载正常，无重复网格、解析异常或 Mixin 报错

### feature/lod-and-attachment-mesh（记录：[docs/branchs/feature/lod-and-attachment-mesh.md](docs/branchs/feature/lod-and-attachment-mesh.md)）

#### F03 LOD 模型 mesh 支持（`7281478`）

- [ ] 枪械 display JSON 配置 `lod_display` 且 LOD 模型 JSON 含 `poly_mesh`，未显式设置 `gun_model_type` 时，在低模渲染距离显示网格 LOD 模型，贴图使用 `lod_display.texture`（不是主模型纹理），客户端日志出现 `[cgcmmesh] Loaded poly_mesh gun model '<lod路径>'`
- [ ] 枪械 LOD 模型不含 `poly_mesh` 时保持 CGC 原 cube LOD 模型与纹理，无替换日志、无报错
- [ ] 枪械显式设置 `"gun_model_type": "mesh"` 时，LOD 模型同样按 mesh 类型加载网格并保留 `lod_display.texture`
- [ ] 枪械 `lod_display` 含 `poly_mesh` 但 JSON 损坏 / 解析失败时，保留原 cube LOD 模型与纹理，日志出现 `[cgcmmesh] Failed to load poly_mesh from ...`，不崩溃
- [ ] 配件 display JSON 配置 `lod_display` 且配件 LOD 模型 JSON 含 `poly_mesh`，在非第一人称低模渲染距离（枪上配件、掉落物 / 展示框等 CGC 走 LOD 的路径）显示网格 LOD 模型，贴图使用配件 `lod_display.texture`，日志出现 `[cgcmmesh] Loaded poly_mesh attachment model '<lod路径>'`
- [ ] 配件 LOD 模型不含 `poly_mesh` 或解析失败时保持 CGC 原 cube 模型与纹理，不崩溃
- [ ] 来回移动进出低模距离时 LOD 与主模型切换正常，无重复网格、纹理错乱或闪烁（同一模型已含 LOD 与主模型混用时）
- [ ] 安装注册了其他自定义枪械模型类型的扩展模组时，其模型类型未被 LOD 自动探测替换

#### F04 配件模型 mesh 接入（`dc650ae`）

- [ ] 普通配件模型 JSON 含 `poly_mesh` 时，挂在枪上的配件正常渲染网格几何（mesh-only 与 cube+mesh 混合均正常，保留原 cube 几何）
- [ ] cube-only 配件模型（无 `poly_mesh`）保持 CGC 原模型渲染与探测行为，无额外日志报错
- [ ] 含 `poly_mesh` 的瞄具 / 机瞄仍能识别 `enable_scope` / `enable_sight` 与 `scope_body` / `ocular_ring` / `ocular` / `division` 节点；第一人称开镜模板遮罩、镜身、目镜环与机瞄遮罩正常显示，网格瞄具不黑屏（`division` 与特殊组网格模板渲染见当前测试 F05）
- [ ] 无 `ocular` 网格而只有 cube `ocular` / `division` 的配件行为与 CGC 原版一致，不出现遮罩异常或部件缺失
- [ ] 配件作为独立物品渲染：GUI 显示 slot 贴图、展示框（FIXED）、掉落物（GROUND）、手部 / 第三人称路径显示网格配件，贴图使用配件 `texture_location`
- [ ] 配件在低模距离使用带 `poly_mesh` 的 LOD 模型，贴图使用 `lod_display.texture`，退出低模距离后恢复正常网格主模型
- [ ] 配件模型 JSON 含 `poly_mesh` 但损坏 / 解析失败时保留原 cube 模型正常显示，日志出现 `[cgcmmesh] Failed to load poly_mesh from ...`，不崩溃
- [ ] 执行 `/cgc reload_client` 或资源重载后枪械 / 配件（含 LOD）网格重新加载正常，无重复网格、无解析异常或 Mixin 报错

### feature/core-mesh-support（记录：[docs/branchs/feature/core-mesh-support.md](docs/branchs/feature/core-mesh-support.md)）

#### F01 poly_mesh 核心解析与渲染（`c5ff3b6`）

- [ ] 含 `poly_mesh` 的枪械模型进入游戏后能正常渲染网格：顶点位于对应骨骼 pivot 附近，朝向正确（X 不镜像、Y 上下方向正确、贴图 V 方向正确），无整体错位
- [ ] `normalized_uvs: true` 与 `false`（使用 `description.texture_width` / `texture_height`）两种模型贴图位置均正确
- [ ] 平面法线与绕序：模型外表面不会被 `entityCutout` 背面剔除，受光面明暗正常、无整面全黑或法线反向
- [ ] 骨骼带 `_illuminated` 后缀时，其自身及子骨骼上的 `poly_mesh` 满亮显示；普通骨骼受世界光照影响
- [ ] 同一骨骼或同一模型中同时存在 `cubes` 与 `poly_mesh` 时，方块与网格同时显示、不重复绘制
- [ ] 网格随骨骼动画（旋转 / 位移 / 缩放）正确运动，第一人称、第三人称、掉落物与展示框渲染位置一致
- [ ] 骨骼名含 `translucent` 的网格可正常加载不崩溃（当前随普通渲染管线绘制，分层渲染待 F09）

#### F02 枪械模型 mesh 接入（`104cc76`）

- [ ] 在枪械 display JSON 中显式设置 `"gun_model_type": "mesh"`（或旧键 `"model_type": "mesh"`）后，模型通过 `MeshGunModelObject` 加载并显示 `poly_mesh`
- [ ] 不设置模型类型时，若模型 JSON 含 `poly_mesh` 会自动替换默认模型；客户端日志出现 `[cgcmmesh] Registered gun model type 'mesh'` 与 `[cgcmmesh] Loaded poly_mesh gun model '<namespace>:<path>'`
- [ ] 场景中无 `poly_mesh` 的普通方块枪械行为与 CGC 原版一致，不出现额外日志报错或模型重建问题
- [ ] 模型 JSON 含 `"poly_mesh"` 但内容损坏 / 解析失败时，保留原方块模型正常显示，日志出现 `[cgcmmesh] Failed to load poly_mesh from ...`，游戏不崩溃
- [ ] 若安装注册了其他自定义枪械模型类型的扩展模组，其模型类型未被自动探测替换
- [ ] 含 `poly_mesh` 的枪械在枪械动画、配件（瞄具 / 激光 / 握把 / 弹匣）、开镜定位组、枪口火焰与抛壳流程中工作正常
- [ ] 执行 `/cgc reload_client` 或资源重载后网格枪械重新加载正常，无重复网格、无解析异常或 Mixin 报错
- [ ] 专用服务端与客户端同时安装本模组可正常启动与进服，服务端无客户端 Mixin / 客户端类加载错误

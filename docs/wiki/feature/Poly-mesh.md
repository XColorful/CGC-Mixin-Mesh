[English](#English)

# 枪械、配件与弹药 poly_mesh 网格模型
> wiki 版本：`0.0.0`.5

本模组让自定义枪械永续（CGC）的枪械、配件与弹药模型支持基岩版模型 JSON 中的骨骼级 `poly_mesh` 网格，同时保留原有方块（cube）几何，支持 cube 与 mesh 混合模型。

## 模型要求

- 模型仍放在枪包的 `geo_models/<path>.json` 或 `cgc_models/<path>.json`
- 读取 `minecraft:geometry[0]` 的 `description.texture_width` / `description.texture_height`，以及各骨骼的 `poly_mesh`（`normalized_uvs`、`positions`、`normals`、`uvs`、`polys`）
- 顶点按骨骼 `pivot` 转换到骨骼局部空间：X 不翻转、Y 翻转、V 翻转
- 强制平面着色：按每个面首三个顶点计算法线，并按多面体外向 / 内向多数决自动校正绕序；三角形会补一个重复末顶点组成退化四边形，不对任意多边形做通用三角剖分
- 骨骼名带 `_illuminated` 时，其自身与子骨骼上的网格满亮显示

## 启用方式

- 枪械显式指定：在枪械 display JSON 中写 `"model_type": "mesh"`（或新键 `"gun_model_type": "mesh"`）
- 枪械自动探测：未指定模型类型（或指定为 `default`）时，如果主模型或 `lod_display.model` 的模型 JSON 含 `poly_mesh`，自动替换默认枪械模型 / LOD 模型；模型无网格、解析失败或使用其他扩展模组注册的自定义模型类型时保持原模型
- 配件自动探测：配件普通模型与 `lod_display.model` 的模型 JSON 含 `poly_mesh` 时，把网格挂接到配件模型；无网格或解析失败时保持 cube-only 模型与原有瞄具数据
- 弹药自动探测：弹药 display JSON 的 `model`、`ammo_entity_display.model`、`shell_display.model` 对应模型 JSON 含 `poly_mesh` 时，分别为弹药物品、弹药实体与药壳模型追加网格；无网格或解析失败时保持原 cube 模型
- 网格挂接在 CGC 原生骨骼模型上，保留枪械动画、配件、定位组（瞄具 / 枪口火焰 / 弹匣等）、瞄具元数据（`enable_scope` / `enable_sight`、镜身 / 目镜环 / 分划路径）与静态烘焙流程；LOD 模型继续使用各自 `lod_display.texture` 纹理，弹药模型继续使用各自 display 纹理

## 当前支持范围

- 支持枪械主模型、枪械 LOD 模型、配件普通模型与配件 LOD 模型
- 配件瞄具的 `ocular` / `ocular_sight` / `ocular_scope`、`ocular_ring`、`division` 网格参与第一人称开镜 / 机瞄模板测试与目镜遮罩渲染，`scope_body` 网格随配件主体正常渲染；与 cube 瞄具混合时两者均正常显示
- 弹药展示模型（物品手部 / 掉落物 / 展示框 / 展示）、弹药实体模型与药壳模型支持 `poly_mesh`；GUI 物品图标仍使用 CGC 原 slot 贴图，3D 模型（含网格）用于非 GUI 上下文
- 换弹动画期间 `additional_magazine` 与 `magazine` 副本的 `poly_mesh` 网格随附加弹匣动画姿态与可见性显示，保留原 cube 几何与换弹动画
- 骨骼名包含 `translucent`（不区分大小写）的网格拆到独立 `entityTranslucentCull` 半透明层：先绘制不透明部分再刷写半透明层；半透明判定仅按骨骼名，半透明网格不进入静态烘焙 VBO（每帧提交）；世界场景按贴图在实体渲染后批量刷写，第一人称 / 光影 / 瞄具模板 / GUI 立即刷写；使用非 CGC `RenderType` 工厂构造渲染类型时退回普通管线
- 方块展示模型尚未支持 `poly_mesh`

# English
> wiki version: `0.0.0`.5

This mod lets Custom Gun Continued (CGC) gun, attachment and ammo models use bone-level `poly_mesh` geometry from Bedrock model JSON while keeping the original cube geometry, so cube and mesh mixed models are supported.

## Model requirements

- Models still live at `geo_models/<path>.json` or `cgc_models/<path>.json` in the gun pack
- Reads `description.texture_width` / `description.texture_height` and each bone's `poly_mesh` (`normalized_uvs`, `positions`, `normals`, `uvs`, `polys`) from `minecraft:geometry[0]`
- Vertices are converted into bone-local space relative to the bone `pivot`: X unchanged, Y flipped, UV V flipped
- Flat shading is forced: each face normal comes from its first three vertices, and winding is auto-corrected by outward / inward majority voting; triangles get a duplicated last vertex to form a degenerate quad, and arbitrary polygons are not triangulated
- Bones with the `_illuminated` suffix render their own and descendant mesh geometry at full brightness

## Enabling

- Gun explicit: set `"model_type": "mesh"` (or the newer `"gun_model_type": "mesh"`) in the gun display JSON
- Gun auto-detection: when no model type is set (or `default` is set), a main model or `lod_display.model` JSON containing `poly_mesh` automatically replaces the default gun model / LOD model; models without mesh, failed parses, and custom model types registered by other addons keep the original model
- Attachment auto-detection: when an attachment normal model or `lod_display.model` JSON contains `poly_mesh`, the mesh is attached to the attachment model; models without mesh or with failed parses keep the cube-only model and existing scope data
- Ammo auto-detection: when the model JSON referenced by ammo display `model`, `ammo_entity_display.model` or `shell_display.model` contains `poly_mesh`, mesh geometry is appended to the ammo item, ammo entity and shell models; models without mesh or with failed parses keep the original cube model
- Meshes attach to CGC's native bone model, preserving gun animations, attachments, locator nodes (scopes, muzzle flash, magazines, etc.), scope metadata (`enable_scope` / `enable_sight`, scope body / ocular ring / division paths) and the static baking pipeline; LOD models keep using their own `lod_display.texture`, and ammo models keep using their display textures

## Current scope

- Supports gun main models, gun LOD models, attachment normal models and attachment LOD models
- Attachment scope `ocular` / `ocular_sight` / `ocular_scope`, `ocular_ring` and `division` meshes take part in first-person scope / sight stencil masking and ocular masking, while `scope_body` meshes render with the attachment body; cube and mesh mixed scopes both render correctly
- Ammo display models (item hand / ground / item frame / display), ammo entity models and shell models support `poly_mesh`; the GUI item icon still uses CGC's original slot texture, while the 3D model (including mesh) is used in non-GUI contexts
- During reload animations, `poly_mesh` geometry in the `additional_magazine` subtree and the `magazine` copy follows the additional magazine pose and visibility while keeping cube geometry and the reload animation
- Meshes on bones whose name contains `translucent` (case-insensitive) are split into a separate `entityTranslucentCull` translucent pass: opaque parts are drawn first, then the translucent layer is flushed; detection uses bone names only, and translucent meshes are not baked into the static VBO (submitted per frame); world renders batch-flush per texture after entities, while first-person / shaders / scope stencil / GUI flush immediately; render types not created through CGC's `RenderType` factory fall back to the normal pipeline
- Block display models do not support `poly_mesh` yet

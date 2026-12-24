[English](#English)

# 枪械 poly_mesh 网格模型
> wiki 版本：`0.0.0`.1

本模组让自定义枪械永续（CGC）的枪械模型支持基岩版模型 JSON 中的骨骼级 `poly_mesh` 网格，同时保留原有方块（cube）几何，支持 cube 与 mesh 混合模型。

## 模型要求

- 模型仍放在枪包的 `geo_models/<path>.json` 或 `cgc_models/<path>.json`
- 读取 `minecraft:geometry[0]` 的 `description.texture_width` / `description.texture_height`，以及各骨骼的 `poly_mesh`（`normalized_uvs`、`positions`、`normals`、`uvs`、`polys`）
- 顶点按骨骼 `pivot` 转换到骨骼局部空间：X 不翻转、Y 翻转、V 翻转
- 强制平面着色：按每个面首三个顶点计算法线，并按多面体外向 / 内向多数决自动校正绕序；三角形会补一个重复末顶点组成退化四边形，不对任意多边形做通用三角剖分
- 骨骼名带 `_illuminated` 时，其自身与子骨骼上的网格满亮显示

## 启用方式

- 显式指定：在枪械 display JSON 中写 `"model_type": "mesh"`（或新键 `"gun_model_type": "mesh"`）
- 自动探测：未指定模型类型（或指定为 `default`）时，如果模型 JSON 含 `poly_mesh`，自动替换默认枪械模型；模型无网格、解析失败或使用其他扩展模组注册的自定义模型类型时保持原模型
- 网格挂接在 CGC 原生骨骼模型上，保留枪械动画、配件、定位组（瞄具 / 枪口火焰 / 弹匣等）与静态烘焙流程

## 当前支持范围

- 仅枪械主模型；LOD 模型、配件模型、弹药模型与方块展示模型尚未支持 `poly_mesh`
- 骨骼名含 `translucent` 的半透明网格会被识别，但暂随普通渲染管线绘制（半透明分层与批量刷写待后续版本）
- `ocular` / `ocular_ring` / `division` 隐藏组与子树渲染 / 模板渲染接口已在核心层提供，瞄具模板接入待后续版本

# English
> wiki version: `0.0.0`.1

This mod lets Custom Gun Continued (CGC) gun models use bone-level `poly_mesh` geometry from Bedrock model JSON while keeping the original cube geometry, so cube and mesh mixed models are supported.

## Model requirements

- Models still live at `geo_models/<path>.json` or `cgc_models/<path>.json` in the gun pack
- Reads `description.texture_width` / `description.texture_height` and each bone's `poly_mesh` (`normalized_uvs`, `positions`, `normals`, `uvs`, `polys`) from `minecraft:geometry[0]`
- Vertices are converted into bone-local space relative to the bone `pivot`: X unchanged, Y flipped, UV V flipped
- Flat shading is forced: each face normal comes from its first three vertices, and winding is auto-corrected by outward / inward majority voting; triangles get a duplicated last vertex to form a degenerate quad, and arbitrary polygons are not triangulated
- Bones with the `_illuminated` suffix render their own and descendant mesh geometry at full brightness

## Enabling

- Explicit: set `"model_type": "mesh"` (or the newer `"gun_model_type": "mesh"`) in the gun display JSON
- Auto-detection: when no model type is set (or `default` is set), a model JSON containing `poly_mesh` automatically replaces the default gun model; models without mesh, failed parses, and custom model types registered by other addons keep the original model
- Meshes attach to CGC's native bone model, preserving gun animations, attachments, locator nodes (scopes, muzzle flash, magazines, etc.) and the static baking pipeline

## Current scope

- Gun main models only; LOD models, attachment models, ammo models and block display models do not support `poly_mesh` yet
- Translucent meshes on bones whose name contains `translucent` are identified, but currently render through the normal pipeline (translucent layering and batching are planned later)
- Hidden groups (`ocular` / `ocular_ring` / `division`) and subtree / stencil rendering interfaces are available in the core layer; scope stencil integration is planned later

# 分支处理记录：fix/review-infrastructure

> 本文件保存 `fix/review-infrastructure` 分支对跨版本基础设施 review 清单的核对结论、修复内容、构建验证与未验证项。
> 游戏内手动测试主清单见根目录 [TESTING.md](../../../TESTING.md)；本分支未新增功能，未改动测试清单。

## 基本信息

- 分支：`fix/review-infrastructure`
- 基线：`core1.20.1`（`aa6f22b Merge pull request #6 from XColorful/fix/mixin-config-audit`）
- 参考：`D:\Github\CGC-Mixin-Addon`（`fix/review-infrastructure`，`9525afe` 只读）、`D:\Github\CGC-Tactical-Addon`、`D:\Github\Custom-Gun-Continued`（`core1.20.1` 只读）、`.claude/skills/ai-generation-convention/SKILL.md`、CGC `resource-location-usage-convention`
- 代码提交：`2d5d024 fix: align mesh infrastructure with CGC and Tactical conventions`、`9c4957d fix: rely on class-level AI annotations for new types`
- 运行时验证：**未执行**（仅编译、reobf、jar 与静态检查）

## Review 清单逐项核对

| # | 核对项 | 结论与处理 |
| --- | --- | --- |
| 1 | 模组主类 | **已修**：`CgcmMesh` 补充 `McSide` 状态、`init(McSide)` 与 `getMcSide()`，并为类/方法补 AI 标记；无旧 modid 迁移依据，不新增 `MOD_ID_OLD1`。`CgcmMeshForge` 改为 CGC/Tactical 风格无参构造，改用 `CustomGunForge.getDist()`。 |
| 2 | 事件注册 | **已修**：core 无 Forge 事件注解/import，沿用 CGC `IEventHandler` 与 `getEventRegister()`，但原注册散落在客户端 setup；新增 `client/event/custom/ClientEventHandlers` 并在 `CgcmMeshClient.init()` 注册 `MeshRenderStats`/`MeshTranslucentBatch`。客户端 setup 监听迁至平台侧 `forgeclient/init/ForgeClientSetup`（`@Mod.EventBusSubscriber` + `FMLClientSetupEvent.enqueueWork`）。 |
| 3 | 配置 | **已核对并收口**：原实现已使用 CGC `IModConfigSpecBuilder`/`IModConfigSpec`/`ModConfigType`，无裸 `ForgeConfigSpec`。删除仅转发调用的平台包装 `forgeclient/config/ForgeClientMeshConfig`，改由 core `MeshClientConfig.init()` 直接向 CGC builder 注册客户端配置；配置路径/注释集中到 `core/api/config/ClientModConfigTag`。 |
| 4 | 按键 | **无需修改**：模组无客户端按键逻辑，无 `KeyMapping`/`RegisterKeyMappingsEvent`/`CustomInputKey` 使用。 |
| 5 | 网络 | **无需修改**：模组无网络包，无 `SimpleChannel`/`NetworkRegistry`/裸 `inventory.selected`。 |
| 6 | SendUtils | **无需修改**：无客户端发包/网络通道，不新增空壳 `SendUtils`。 |
| 7 | 指令 | **无需修改**：模组无指令注册。 |
| 8 | 标签（Tag） | **已修**：无物品/方块/实体/用户可见 tag 与语言文件；将分散的模型 JSON 与资源目录字面量收口：新增 `core/api/resource/assets/model/bedrock/geometry/PolyMeshTag`（`poly_mesh` 及内部键、半透明骨骼标记），复用 CGC `BedrockModelTag`/`_GeometryModelTag`/`_BoneTag`/`_DescriptionTag`/`AssetsFolderName`/`NodeName.Prefix`，替换原硬编码字符串。语言键无变化。 |
| 9 | 日志 | **无需修改**：仅主类 `CgcmMesh` 创建 `LogUtils.getLogger()`，其余代码统一使用 `CgcmMesh.LOGGER`。 |
| 10 | 命名与可空 | **已修**：无 `gunStack`/`ammoStack`/`GunId`/物品 getter；`GeoMeshResource` 移除 `Optional<Resource>` 改用 `@Nullable`，可空返回/参数补 `@Nullable`（`findModelLocation`、`loadRaw`、`containsPolyMesh`、`computeSubtreeBoundsInBoneSpace`、附件挂接参数与可空局部值等）；`ResourceLocation` 局部变量统一 `var` + `location` 后缀，相关字段/局部/方法改为 `TEXTURE_LOCATIONS`、`PENDING_TEXTURE_LOCATIONS`、`textureLocationOf`、`textureLocation` 等命名，并调整含 `ResourceLocation` 参数的方法换行。 |
| 11 | 背包能力 | **无需修改**：模组无物品栏能力代码，无 `IItemHandler`/`ForgeCapabilities`/Capability 使用。 |
| 12 | 平台隔离 | **已核对并修**：core 无 `net.minecraftforge.*`/`net.neoforged.*`/Bukkit/第三方模组 import；平台入口去除直接 `FMLLoader.getDist()`，统一走 CGC `CustomGunForge.getDist()`；Forge 事件均在 `forge`/`forgeclient` 侧。 |
| 13 | 注册时机 | **已核对并修**：模型类型仍在 `FMLClientSetupEvent.enqueueWork` 注册（保持 CGC 资源加载前注册）；事件注册迁到客户端 mod init（对齐 Tactical/Addon），配置注册仍处于 mod init 阶段且与 CGC 配置 builder 一致；模组无网络/规则等需 `CommonSetup` 的内容。 |
| 14 | 包归类与旧文件 | **已修**：清理空壳平台配置类 `ForgeClientMeshConfig`；新增类型按 CGC 包结构落到 `client/event/custom`、`core/api/config`、`core/api/resource/assets/model/bedrock/geometry`、`forgeclient/init`；修正 `MeshRenderTypeTextures` 中仍写“forgeclient 侧 Mixin”的过期注释；Mixin 放置与四份 mixin 配置登记保持上一次审计结果（9 个客户端 Mixin 在 core，forge 两侧配置为空占位）。全局无 `@NeedHumanReview(todo = ...)`。 |

## 构建与静态检查

- 构建命令：`JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`
- 结果：退出码 `0`，`BUILD SUCCESSFUL`（最终一次 15s，`12 actionable tasks: 8 executed, 4 up-to-date`）；无编译警告/错误，Mixin 注解处理器生成 refmap。
- `core` 静态检查：
  - `grep -rn "^import .*\(net\.minecraftforge\|net\.neoforged\|org\.bukkit\|top\.theillusivec4\|net\.p3pp3rf1y\|net\.fxnt\)" core/src/main/java` 无结果；
  - core 无 `@Mod.EventBusSubscriber`/`@SubscribeEvent`/`net.minecraftforge`；
  - `LogUtils`/`Logger` 仅 `CgcmMesh` 创建；
  - `Optional`、`inventory.selected`、`ForgeConfigSpec`、`KeyMapping`、`SimpleChannel`、`NetworkRegistry`、`IItemHandler`、`ForgeCapabilities`、`gunStack`/`ammoStack`/`gunId` 均为 `0` 处；
  - `@NeedHumanReview(todo` 为 `0` 处；
  - 仅 `GeoMeshResource` 中通过 CGC `IMcRegistry#createResourceLocation` 拼接模型资源路径，其余临时 `ResourceLocation` 均使用 `var` 与 `location` 后缀。
- jar 校验：`cgcmmesh-0.0.0-forge-1.20.1.jar` 含新类 `ClientEventHandlers`、`ClientModConfigTag`、`PolyMeshTag`、`ForgeClientSetup`，不再含 `ForgeClientMeshConfig`；四份 mixin 配置与 refmap 均在包内，manifest `MixinConfigs` 为四个配置拼接。
- 资源与依赖：未新增/修改美术、音频、语言等资源；未修改 `build.gradle`/`gradle.properties` 依赖；未修改 `.claude/skills/ai-generation-convention/SKILL.md`。
- 新增 AI 标记（相对基线 `aa6f22b` 的新增行）：`@PureAiGenerated` +5，`@NeedHumanReview` +5（`CgcmMesh` 1/1、`ClientEventHandlers` 1/1、`ClientModConfigTag` 1/1、`PolyMeshTag` 1/1、`ForgeClientSetup` 1/1）。按补充规则，类已挂 `@PureAiGenerated` 与 `@NeedHumanReview` 时由类级注解覆盖类内方法，不再重复给方法添加 AI 注解。

## Wiki 同步

- 本次仅为内部基础设施整理与代码收口，配置路径/配置键/默认值/指令/渲染行为未变化，无需更新 `docs/wiki/` 与本地 `../CGC-Mixin-Mesh.wiki/`。

## 未验证项

- 未启动客户端/专用服务端实机验证：`CgcmMeshForge` 无参构造与客户端 `ForgeClientSetup` 事件订阅加载、客户端配置生成/热重载（`config/cgcmmesh-client.toml` 路径与默认值保持不变）、`ClientEventHandlers` 事件注册日志、模型类型注册时序与全部 poly_mesh 渲染路径。
- 现有 `TESTING.md` 中手动测试项仍全部未执行/未勾选；本次未新增测试项。
- 新引入的 CGC 常量引用（`AssetsFolderName`、`BedrockModelTag`、`_GeometryModelTag`、`_BoneTag`、`_DescriptionTag`、`NodeName.Prefix`）已通过编译，但运行时取值与原有字面量一致性的最终确认需随现有游戏测试一起验证。

# 分支处理记录：fix/mixin-config-audit

> 本文件保存 `fix/mixin-config-audit` 分支的审计结论、处理内容与验证结果。
> 测试主清单仍见根目录 [TESTING.md](../../TESTING.md)；本分支未新增游戏内测试项。

## 基本信息

- 分支：`fix/mixin-config-audit`（基于 `core1.20.1` 最新 `5d35cda Merge pull request #5 from XColorful/feature/magazine-and-translucent-mesh`）
- PR：https://github.com/XColorful/CGC-Mixin-Mesh/pull/6（已合并）
- 基线：`core1.20.1`（`5d35cda`）；CGC 参考 `core1.20.1`（`f0991ebbb`）
- 范围：Mesh 完成度只读审计、Mixin 放置与 Mixin 配置修复
- 运行时验证：**未执行**（仅编译与 jar 内容校验）

## 完成度审计结论（只读）

- `TODO.md` 中所有条目均已处于终态：
  - F01–F06、F08–F09、F13–F15：已完成，对应实现文件均存在（`PolyMesh` / `PolyMeshModel`、`MeshGunModelType` / `MeshGunModelObject`、`MeshAttachmentSupport`、`ScopeMeshSupport`、`AdditionalMagazineMeshRenderer`、`TranslucentMeshSupport`、`MeshRenderStats`、`MeshClientConfig` 等）。
  - F07、F16–F18：已标记为阻塞；F10–F12：CGC 已内置；F19–F21：不适用。
- 未发现 TODO 中遗漏的可立即实施项；已知限制（动态隐藏标志的静态烘焙失效、F13 完整拆分 cube/mesh 烘焙层、F09 半透明每帧 CPU 发射等）均已在 `TODO.md` 与各功能 Wiki 中记录。
- `docs/branchs/feature/` 下五个功能分支记录齐全；`docs/wiki/` 与本地 `../CGC-Mixin-Mesh.wiki/` 内容一致；工作区在修改前干净。
- 文档同步小问题（未在本次修改范围内改动）：`TESTING.md` 顶部仍写「当前分支：`feature/magazine-and-translucent-mesh`」，该分支已合并回 `core1.20.1`；所有手动测试项仍未执行/未勾选。

## Mixin 放置与配置审计发现的问题

对照 CGC：CGC 的通用 Mixin 放在 `core`（`core/.../mixin`、`core/.../client/mixin`），平台相关 Mixin 放在 `forge-compat`（`forge/.../mixin`、`forgeclient/.../mixin`）；Mixin 配置 `core` 侧为 `customgun.mixins.json` / `customgunclient.mixins.json`（位于 `core/src/main/resources`），`forge` 侧为 `customgunforge.mixins.json` / `customgunforgeclient.mixins.json`（位于 `forge-compat/src/main/resources`）；`gradle.properties` 用 `mixin_config_file` 与 `mixin_config_file_forge` 区分，`forge-compat/build.gradle` 的 jar manifest `MixinConfigs` 拼接两组配置。

审计发现：

1. **9 个客户端 Mixin 全部放在 forge 侧，但均不依赖 Forge。**
   `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/` 下的 `AttachmentModelRenderMixin`、`BakedMeshMixin`、`ClientAmmoIndexInstanceMixin`、`ClientAttachmentIndexInstanceMixin`、`ClientRenderUtilsRenderTypeMixin`、`GunDisplayInstanceMixin`、`GunLoaderMixin`、`ModelObjectRenderMixin`、`StaticBakeMixin` 均无 `net.minecraftforge.*` import，未引用 Forge 事件/API/扩展接口；目标均为 CGC `core` 模块中的类（`_AttachmentModelRender`、`BakedMesh`、`ClientAmmoIndexInstance`、`ClientAttachmentIndexInstance`、`ClientRenderUtils$RenderType_`、`GunDisplayInstance`、`_GunLoader`、`ModelObject`、`StaticBake`），只使用 Minecraft / CGC 与 Mixin API。按放置规则属于 core 侧通用客户端 Mixin。
2. **core 侧的客户端 Mixin 配置 `package` 指向 forge 包。**
   `core/src/main/resources/cgcmmeshclient.mixins.json` 的 `package` 原为 `dev.xcolorful.cgcmixin.mesh.forgeclient.mixin`，位于 `core` 资源中却引用 `forge-compat` 的类；
   `forge-compat` 缺少自己的 Mixin 配置目录/文件，`core` 侧没有对应的通用客户端 Mixin 包。此前 jar 因 manifest 把 `cgcmmeshclient.mixins.json` 直接列入 `MixinConfigs` 而能加载这些 Mixin，但模块归属与 CGC 约定不一致，且 `core` jar 内的配置引用了 core jar 中不存在的类。
3. **forge 侧 Mixin 配置缺失。**
   `forge-compat/src/main/resources/` 下没有 `cgcmmeshforge.mixins.json` / `cgcmmeshforgeclient.mixins.json`；`gradle.properties` 没有 `mixin_config_file_forge`；`forge-compat/build.gradle` 的 `MixinConfigs` 只写 `mixin_config_file`。
4. **其余项核对正常。**
   - `core` 侧无任何 Mixin 引用 Forge 类；
   - 9 个 Mixin 均已登记在客户端数组，无 `server` 条目，无遗漏或重复；
   - `minVersion` 0.8、`compatibilityLevel: JAVA_17`、`refmap: cgcmmesh.refmap.json`、`injectors.defaultRequire: 1` 齐全；
   - `forge-compat/build.gradle` 已启用 Mixin Gradle 插件并 `add sourceSets.main, "cgcmmesh.refmap.json"`，`annotationProcessor` 使用 `org.spongepowered:mixin:0.8.5:processor`，`ProcessResources` 与 `jar` 均从 `core` 汇总资源/输出；
   - `core/build.gradle` 不配置 Mixin 注解处理器，与 CGC 一致（core 源码由 forge-compat 合并编译并生成 refmap）；
   - 所有 Mixin 目标均为 CGC 类且 `remap = false`，refmap `mappings` / `data` 为空属预期。

## 修改内容

- 将 9 个 Forge 无关的客户端 Mixin 从 `forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/` 迁移到 `core/src/main/java/dev/xcolorful/cgcmixin/mesh/client/mixin/`，并将 package 改为 `dev.xcolorful.cgcmixin.mesh.client.mixin`；保留原有 `@PureAiGenerated` 与 `@NeedHumanReview` 标记，未改动方法实现。
- `core/src/main/resources/cgcmmeshclient.mixins.json`：`package` 改为 `dev.xcolorful.cgcmixin.mesh.client.mixin`，9 个客户端 Mixin 条目保持不变。
- 新增 `forge-compat/src/main/resources/cgcmmeshforge.mixins.json`（`package: dev.xcolorful.cgcmixin.mesh.forge.mixin`，`mixins: []`，作为后续 Forge 通用 Mixin 的配置入口）。
- 新增 `forge-compat/src/main/resources/cgcmmeshforgeclient.mixins.json`（`package: dev.xcolorful.cgcmixin.mesh.forgeclient.mixin`，`client: []`，作为后续 Forge 客户端 Mixin 的配置入口）。
- `gradle.properties`：新增 `mixin_config_file_forge=cgcmmeshforge.mixins.json,cgcmmeshforgeclient.mixins.json`。
- `forge-compat/build.gradle`：jar manifest `MixinConfigs` 改为 `mixin_config_file + "," + mixin_config_file_forge`，与 CGC 对齐。

## 验证结果

- 先执行 `JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :core:clean :forge-compat:clean --offline`，避免迁移后残留旧构建产物。
- 执行 `JAVA_HOME="E:/Software/Minecraft/JDK/jdk-17" ./gradlew :forge-compat:compileJava :forge-compat:reobfJar --offline`：退出码 0，`BUILD SUCCESSFUL in 27s`，12 actionable tasks（10 executed，2 up-to-date）；`:core:compileJava`、`:forge-compat:compileJava`、`:forge-compat:reobfJar` 均成功，Mixin 注解处理器生成 refmap。
- 检查 `forge-compat/build/libs/cgcmmesh-0.0.0-forge-1.20.1.jar`：
  - `META-INF/MANIFEST.MF` 的 `MixinConfigs` 包含四个配置（`cgcmmesh.mixins.json`、`cgcmmeshclient.mixins.json`、`cgcmmeshforge.mixins.json`、`cgcmmeshforgeclient.mixins.json`，manifest 按规范折行）；
  - 根目录包含四份 mixin json 与 `cgcmmesh.refmap.json`（内容为 `{"mappings": {}, "data": {}}`）；
  - 9 个 Mixin 类位于 `dev/xcolorful/cgcmixin/mesh/client/mixin/`，`dev/xcolorful/cgcmixin/mesh/forgeclient/mixin/` 无残留 class，jar 内无重复条目；
  - `core/build/libs/cgcmmesh-0.0.0-core.jar` 也包含迁移后的 9 个 Mixin 类以及更新后的 `cgcmmeshclient.mixins.json`。

## 未验证项与后续注意

- 未启动游戏/专用服务端验证 Mixin 在 Forge 运行时实际应用、客户端专用加载与 CGC 渲染行为；所有 `TESTING.md` 手动项仍未执行。
- `cgcmmeshforge.mixins.json` / `cgcmmeshforgeclient.mixins.json` 当前为空数组占位；后续新增引用 Forge 的 Mixin 时必须放入 `forge-compat/.../forge` 或 `forgeclient` 并登记到对应配置，不要放回 core。
- 同级 Mixin 扩展仓库（CGC-Mixin-Addon、CGC-Mixin-Overrider、CGC-Mixin-GunLib、CGC-Mixin-Tweaks）也存在 forge/forgeclient 包 Mixin 不直接引用 Forge、但配置放在 core 资源目录的同类结构风险，本次未修改，可按相同判据审计。

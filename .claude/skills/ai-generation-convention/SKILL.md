---
name: ai-generation-convention
description: 涉及 CGC Mixin Mesh 仓库的任何修改都必须先阅读的规范：AI 生成代码标记与汇报、core/平台模块边界、优先参考与复用 CGC 结构与基建、Wiki 维护与同步、游戏测试流程与测试清单、审核反馈响应、提交署名
---

## 目的

- 本模组基本全部由 AI 生成，通过标记追踪代码的审查状态
- 让任务的更新内容、测试方式与待审查代码规模可追踪
- 用户审核与 Agent 修改的迭代协作

## 背景

- README 已说明项目代码有相当一部分由 AI 生成，本仓库代码统一视为 AI 生成，人工预计不编写代码
- 缺少标记时，维护者难以区分哪些代码经过人工审查、哪些代码不能作为稳定 API 或标准示范
- 用户提出审核意见后，Agent 执行修改流程

## AI 标记与审查

- 保留 `PureAiGenerated` 与 `NeedHumanReview` 两个注解
- `PureAiGenerated` 标记 AI 生成的代码，`NeedHumanReview` 标记其中待人工审查的部分
- 审核意见可通过 `NeedHumanReview#todo`（需要执行修改的内容）、`NeedHumanReview#comments`（注释说明）与 `PureAiGenerated#comments`（注释说明）标注
- 审查进度通过移除标记体现：移除 `NeedHumanReview` 仅表示维护者审查过代码，移除 `PureAiGenerated` 表示维护者已完全浏览并认可其设计实现
- 包含 `PureAiGenerated` 的代码默认不作为稳定 API 与标准示范，同构模仿其生成的代码仍需继续添加标记
- 具体标记规则以 `dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated` 与 `dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview` 注解文档为准

## 模块边界与平台隔离

- `core` 模块只放跨平台逻辑、CGC API 与 Minecraft 原版 API 调用，**禁止平台侧 import**（Forge：`net.minecraftforge.*`；NeoForge：`net.neoforged.*`；以及其他加载器/运行时专属 API）
- 配置注册、事件订阅、网络通道、KeyMapping、Capability/`IItemHandler`、加载器入口等平台相关实现放到平台侧适配包：
  - Forge 通用：`forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forge/`
  - Forge 客户端：`forge-compat/src/main/java/dev/xcolorful/cgcmixin/mesh/forgeclient/`
- 平台能力通过接口/适配器暴露给 `core`，不把平台类型泄漏到 `core` 的字段、方法签名或公开 API
- `core` 模块包结构遵循 CGC：
  - 通用/服务端与共享代码：`dev.xcolorful.cgcmixin.mesh.core.*`（按功能需要建立 `api`、`compat`、`config`、`event`、`feature`、`network`、`rule` 等子包）
  - 客户端代码：`dev.xcolorful.cgcmixin.mesh.client.*`（按功能需要建立 `command`、`compat`、`config`、`event`、`feature`、`gui`、`input` 等子包）
  - 根包 `dev.xcolorful.cgcmixin.mesh` 仅保留模组入口 `CgcmMesh` 与既有客户端入口 `CgcmMeshClient`
- `forge-compat` 平台包结构遵循 CGC：
  - 通用适配与 Mixin：`dev.xcolorful.cgcmixin.mesh.forge.*`、`dev.xcolorful.cgcmixin.mesh.forge.mixin.*`
  - 客户端适配与 Mixin：`dev.xcolorful.cgcmixin.mesh.forgeclient.*`、`dev.xcolorful.cgcmixin.mesh.forgeclient.mixin.*`
- Mixin 放置与配置登记遵循 CGC 的 core / forge 两侧结构：
  - 不依赖平台 API（不 import 或引用 `net.minecraftforge.*`、`net.neoforged.*` 等）的 Mixin 放 `core` 侧（通用放 `...core.mixin`，客户端放 `...client.mixin`），登记到 `core/src/main/resources/` 下的 core mixin 配置（`mixin_config_file`）
  - 引用 Forge 类或接口的 Mixin 放 `forge` / `forgeclient` 侧，登记到 `forge-compat/src/main/resources/` 下的 forge mixin 配置（`mixin_config_file_forge`）
  - `forge-compat/build.gradle` 的 manifest `MixinConfigs` 拼接 core 与 forge 两侧配置；新增或迁移 Mixin 时必须同步更新对应配置与包名，不得出现 forge 侧 Mixin 类未在 mixin 配置中登记的情况
- 新增平台 API 用法时按项目规则报告，由用户决定是否需要兼容封装

## 优先参考并复用 CGC

- 实现功能前先检查 CGC 本体与文档：是否已有同类结构可直接参考（照着 CGC 的既有写法与目录布局做）或现有基础设施可直接复用
  - 网络：优先使用 CGC 的 `IMessage<T>`、`INetworkAdapter`、`NetworkHandler`、`SendUtils` 等既有通道与注册方式，不要在 本模组内另建 `SimpleChannel`、`NetworkRegistry`、独立协议号或平行网络注册表
  - 配置：优先复用 CGC `IModConfigSpecBuilder` / `IModConfigSpec` 或现有配置入口
  - 其他：平台层包结构、模组加载检测、事件/注册、兼容访问等，都先对照 CGC 现有实现
- 平台侧代码（如 Forge 入口、事件、注册）按 CGC 的模块/包结构组织到 `forge` / `forgeclient` 适配层，不放进 `core`；Mixin 按上方“Mixin 放置与配置登记”规则选择 core 或 forge 侧；不要脱离 CGC 既有布局自行发明一套平行结构
- 只有 CGC 没有等价能力时才在平台层实现适配器；若 CGC 抽象缺失或与需求冲突，先记录并询问，不要自行在 core 或 本模组内另建基础设施
- 需要兼容第三方模组时可以引入其编译期依赖，直接调用其公开 API，不强制使用反射；可选兼容仍需保留安装检测与 API 结构不符/链接失败时的降级熔断，保证未安装该模组时不崩溃。兼容依赖坐标按 CGC 写法写入 `gradle.properties`，`build.gradle` 只引用属性并统一使用 `compileOnly`，不添加 `implementation` / `runtimeOnly` 运行或测试依赖


## Wiki 维护与同步

- 变更涉及公开功能、配置、指令或行为时，检查 `docs/wiki/` 是否需要同步更新；Wiki 内容与 CGC Wiki 写法保持一致（中英双语，中文在前、`[English](#English)` 锚点，页首写 `> wiki 版本：` / `> wiki version:`）
- 目录与命名：源码仓库 `docs/wiki/` 是层级目录；本地 `../CGC-Mixin-Mesh.wiki/` 是扁平目录（去掉子目录，页面标题空格替换为 `-`，如 `command/Debug command.md` → `Debug-command.md`，`Home.md` / `_Sidebar.md` 保持在根）。两边内容保持一致，手动同步，仓库没有 GitHub Actions 自动同步
- 链接统一参考 CGC 写法：页面间使用完整 GitHub Wiki URL（`https://github.com/XColorful/CGC-Mixin-Mesh/wiki/<Page-Name>`，英文段落链接追加 `#English`），不要在 `docs/wiki` 写相对层级路径
- 许可证与 CGC 相同：Wiki 文档内容使用 `CC-BY-SA-4.0`，`docs/wiki/LICENSE` 与 `docs/wiki/NOTICE.md` 保持一致（同时同步到 `.wiki` 仓库）；代码仍为 `GPL-3.0-only`
- Wiki 版本号按 CGC 规则：`模组版本`.`wiki版本数`，每次 Wiki 更新 `wiki版本数` 加 1；尚未提交过远端的新文档版本从 `0` 开始
- 如果本次更新内容与 CGC Wiki 已有页面相同/对应（共享规则、通用说明等），同步更新本地 `../CGC-Mixin-Mesh.wiki/` 仓库
- 本仓库与本地 `.wiki` 仓库均由 AI 直接提交，Wiki 更新与代码提交同一级别：随任务同步修改并由 Agent 提交，不需要等待额外提交许可（即不套用 CGC 主仓库“未获提交许可先停下审查”和不得主动提交的规则）；推送远端仍需用户明确批准
- Wiki 只写面向用户的正式文档（功能、配置、指令、兼容性等）；开发期间的测试清单、测试状态、PR 进度与审查反馈只保留在仓库内 `TESTING.md`、`docs/branches/`（或 `docs/branchs/`）与 `TODO.md`，不要写入 Wiki，也不要在 Wiki 中链接测试清单
- 更新 `docs/wiki/` 时同步检查 `Home.md` 与 `_Sidebar.md`

## 游戏测试流程约定

- 用户在对话中给出游戏测试目录后，先把该目录视为本次运行测试的目标目录，并检查其中是否存在 `debug.log`（可能在根目录，也可能是客户端运行目录日志）、`logs/latest.log`、`mods/`、`server.properties` / `eula.txt` 等
- 环境判定：检测本机显卡（如 PowerShell `Get-CimInstance Win32_VideoController`）；没有独立显卡/只有远程显示适配器（Microsoft Remote Display Adapter / Basic Render Driver）时判定为服务端环境，否则为客户端环境；也可结合测试目录是否有 `server.properties` 判断
- 构建完成后，如果目标测试目录下有 `mods/`，先把重混淆后的构建产物（`forge-compat/build/libs/*.jar`，需运行 `./gradlew :forge-compat:reobfJar` 或完整 `build`；仅运行 `:forge-compat:jar` 得到的是未重混淆类，运行时会报 `NoSuchMethodError`）复制进去；如目标是服务端且需要自动测试，可在确认配置后启动服务端（`run.sh` / `run.bat`）做加载与功能日志验证，并检查 `logs/latest.log` / `debug.log`
- 测试完成后检查目标目录的 `debug.log` 是否更新（比较修改时间/大小，并检索 `ERROR`、`Exception`、`Mixin`、`[cgcmmesh-debug]` 等关键行）；如未更新要明确报告，不得假设测试已发生
- 对话中用户给出的其他目录也检查是否存在 `debug.log`，它可能是用户客户端测试产生的日志；读取最新日志辅助判断测试结果
- 测试清单主文档为仓库根目录 `TESTING.md`：新增待测试功能或需要用户验证的行为时，把条目以 `- [ ]` 追加到 `TESTING.md`，写清测试步骤、预期结果与所需 debug 指令，用户在根目录文档直接勾选；分支记录文档（`docs/branches/<分支名>.md` 或 `docs/branchs/<分支名>.md`）保留功能提交与汇总状态，并链接到 `TESTING.md`
- 根目录 `TESTING.md` 只保留未测试项：用户勾选通过（`[x]`）的条目在回填后从根 `TESTING.md` 移除，并把已测试状态与条目归档到分支记录文档（可在分支文档中按功能分组记录），不要长期留在根目录清单
- 测试需要快捷触发功能时，优先补充 debug 指令并在 `TESTING.md` 与 Wiki 调试指令页写明；debug 指令通过日志输出明确标记（`[cgcmmesh-debug]`），便于从 `debug.log` 验证
- 每轮测试/修复后将根 `TESTING.md` 中已勾选通过项移出并归档到分支文档，回填分支文档测试状态与 PR 进度；未做运行时验证必须明确说明

## 工作规范

生成或修改代码时：
- 新增类型或方法添加 `PureAiGenerated`，并配套添加 `NeedHumanReview`（`NeedHumanReview` 放在 `PureAiGenerated` 上一行）；对已有代码的修补遵循注解内的标记规则
- 若类本身已添加 `PureAiGenerated`，类内方法不再重复添加 `PureAiGenerated` / `NeedHumanReview`；仅当类上没有 `PureAiGenerated` 时，方法才按上述规则单独添加 AI 标注
- 所有代码均按 AI 生成处理，统一添加 AI 标记
- 开工前按需加载项目既有 convention skill/文档
- 不得包含原美术资产、音效资产等受 [CC-BY-NC-ND-4.0] 限制的原项目资产；现有 `logo.png`（及 `logo/`）为项目作者自制，可保留；后续不要引入新的美术或音效资产
- 提交前自查：core 是否引入平台 import、是否先查过并复用/照搬 CGC 已有结构与基础设施、平台侧代码是否按 CGC 布局放在 `forge` / `forgeclient`、Mixin 是否按放置规则落位并登记到对应 mixin 配置

任务完成后：
- 说明更新内容
- 说明测试方式（未做运行时验证需明确说明）
- 说明本次新增 `PureAiGenerated` 与 `NeedHumanReview` 数量
- 逐项汇报 TODO/需求状态与未完成/暂缓项

用户提出审核意见后：
- 阅读用户最近的 `review:` 提交与代码中的 `NeedHumanReview#todo` / `comments` / `PureAiGenerated#comments` 标注
- 按 `todo` 逐项执行修改，参考 `comments` 说明
- 说明本次修改内容与测试方式

提交时：
- 本仓库与对应本地 `.wiki` 仓库的修改默认由 Agent 直接提交，不需要等待单独的提交许可；CGC 主仓库才需要人工逐步审核与“未获提交许可先停下审查”，不要套用到本仓库
- 推送远端仍需用户明确批准
- 按用户要求组织提交（如每个功能一个 commit）
- 本仓库的所有提交都添加 `Co-Authored-By` 尾注，署名统一写 `Claude Code`，不使用具体 Claude 模型名（如 `Claude Sonnet`、`Claude Opus`）

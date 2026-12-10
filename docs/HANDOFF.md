# 交接（2026-12-10，自 SFM Wireless Extend 会话）

## 现状

- 项目只有文档：`docs/DESIGN.md`（玩法已与用户逐项对齐）、`docs/research/if-souls-internals.md`（IF Souls 反编译结论）。还没有代码和构建脚本。
- 用户授权：按设计开工，一路做到能在 dt 上的 ATM10 里试玩。上传 CurseForge 等发布动作要另外问。

## 建议顺序

1. **核对版本**：dt 上的 ATM10 实例（`ssh dt`，实例目录 `~/.local/share/PrismLauncher/instances/All the Mods 10 - ATM10/minecraft/mods/`）里 IF Souls / Industrial Foregoing / Titanium 的版本，以它为编译依赖。研究文档基于 ss 本机实例的 1.10.7 / 3.6.38 / 4.0.43，可能不一致。依赖从 Modrinth maven（`maven.modrinth:<slug>:<版本 id>`，注意同版本号可能对应 Forge 版，要用版本 id 精确锁定）或 CurseForge maven 取，二者都找不到时再想办法；只作编译依赖和开发运行依赖，不打包。
2. **搭构建**：照抄 `/data/linus/projects/SFM_Wireless_Extend` 的 Gradle 配置（MDG 2.0.x、NeoForge 21.1.x、foojay、gradle-daemon-jvm.properties、模板化 mods.toml、GameTest 结构文件的做法），模组 ID 建议 `ifsouls_wireless_surge`。
3. **核心逻辑**：无线促速器方块 + 方块实体（内部只收原版促速器的物品栏、绑定列表、每个绑定面各自计时扣魂）、接入灵魂网络、加速逻辑（复刻原版 `serverTick` 的三种情况）、面占用规则（实体优先、无线不可重复绑定）、距离与区块加载判断、服务器配置。
4. **灵魂链接器**：选中、绑定、解绑、提示文字（`en_us` + `zh_cn`）。
5. **GameTest**（用真实 IF Souls 跑）：至少覆盖——绑定后目标机器加速（例如熔炉或任意有 ticker 的方块实体，比较进度）；装 N 个促速器只能绑 N 个面；同面被另一台无线促速器占用时拒绝；实体促速器贴上后无线暂停且不扣魂、拆掉后恢复；超距离拒绝；取出促速器按后绑先解；没有魂时不加速。写完故意改坏规则，确认对应测试会变红。
6. **客户端显示**：手持链接器时的半透明面色块（紫=生效、红=被实体挡住、选中的那台更亮），以及生效面上的特效。特效先在游戏里跟用户确认指的是原版的动画贴图还是管道的幽匿之魂粒子（见 DESIGN 第 4 节）。
7. **素材**：无线促速器方块模型与贴图、链接器物品贴图、logo。用脚本生成并渲染预览图自己先看，再给用户看（可参考 SFM 项目 `tools/art/` 的渲染器和做法；图片经 `https://ss.file.xccxcc.cc/<绝对路径>` 给用户看）。
8. **部署试玩**：见下。

## 部署到 dt 的规矩（用户 ATM10 存档）

- 先确认游戏没开：`ssh dt 'pgrep -a -x java | grep -c "All the Mods 10"'`，非 0 就等用户退出，不要替换正在运行的实例的 jar。
- 先备份存档：`saves/正式测试档` 整个复制到实例里的 `eee-save-backups/正式测试档-<日期时间>-<说明>`，用 `diff -rq` 核对一致。约 6.6G，放后台跑并设超时。
- jar 经 `ssh dt 'cat > .../mods/.tmp && mv ...' < jar` 传过去（文件名带空格时 scp 会报 ambiguous target），传完核对 sha1；替换旧版本时把旧 jar 挪走（不要删）。
- 这个实例里还有 EEE 项目和 SFM Wireless Extend 的 jar，别动它们。

## 从 SFM Wireless Extend 学到的坑

- Gradle 在 GameTest 服务器起不来时也返回 0：只认日志里的 `All N required tests passed`。
- 只在开发环境才有的依赖（比如测试要用的其他模组的运行时依赖）放到单独的 source set 或 runtimeOnly，确认发布 jar 里没有它们。
- GameTest 里用假玩家时，有的模组会往客户端发包导致崩溃，可给假玩家一个丢弃所有发包的连接。
- 每加一条规则的测试，都故意改坏一次规则，确认测试会红（SFM 项目这样验证过领地规则）。
- dt 的游戏日志在实例 `logs/latest.log`，用户报问题时可以直接去读。
- 子代理一律不用 Opus（见全局 CLAUDE.md）；设计和看图的活主会话自己做。

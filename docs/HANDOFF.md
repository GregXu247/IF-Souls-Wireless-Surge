# 交接

## 现状（2026-12-10）

- 1.0.0 已实现：无线灵魂促速器（方块 + 方块实体 + 界面）、灵魂链接器、面占用索引、手持链接器时的面色块、生效面上的灵魂粒子、方块模型/贴图/logo、配方、`en_us` + `zh_cn`。
- 测试：单元测试 7 个（绑定规则），GameTest 16 个（真实 IF Souls 1.10.7）。14 条规则逐条故意改坏都能让对应测试变红（脚本思路见下）。
- 已部署到 dt 的 ATM10 给用户试玩（最新一次 2026-12-10 20:55，含 Ctrl+右键一键绑定、新链接器贴图、冒烟式粒子）；最近的存档备份 `eee-save-backups/正式测试档-20261210-2055-before-ifsw-smoke-particles`，更早一份 `…-1617-before-ifsouls-wireless-surge`。被替换的旧 jar 挪在实例的 `ifsw-old-jars/`。
- 链接器贴图：用户嫌原来的小球不好看，2026-12-10 选了「叉里夹青色灵魂火焰」（第 1 版），已写回 `tools/art/surge_art.py` 并已部署。

- **1.20.1 Forge 移植**（2026-12-11）：分支 `mc/1.20.1`，工作目录 `.claude/worktrees/mc-1.20.1`。单元测试 7 个、GameTest 16 个全过；14 条规则逐条改坏都能让对应测试变红（另有一条把「能连接」改成 false 会让 Titanium 在拆方块时抛异常、整个测试服崩，属于改法本身前后矛盾，不是真 bug）。开发客户端能启动到主菜单。dt 上没有 1.20.1 实例，没实机玩过。1.20.1 失败测试在日志里是 `<测试名> failed!`（1.21.1 是 `failed at`）。
- **已发布 1.0.0 Beta**（2026-12-11）：CurseForge 项目 1867124、Modrinth `hE1kwyC1`（2026-12-13 被拒：AI 生成内容，不再提交）、GitHub 两个预发布 Release，各平台的文件/版本 ID 见 `DESIGN.md` 第 8 节。发版步骤见 `AGENTS.md`「Releasing」。

## 代码地图

- `surge/WirelessSurgeBlockEntity`：核心。物品栏（1 槽，只收 IF Souls 促速器，上限 64）、有序绑定列表（每条带自己的魂计时和状态）、`toggle` 绑定/解绑、`tickServer` 加速、接入/退出灵魂网络（`DefaultSoulNetworkElement`，生命周期照抄 IF Souls 的 `NetworkBlockEntity`）、客户端同步（绑定 + 状态 + 促速器数）。
- `surge/Acceleration`：复刻原版 `SoulSurgeBlockEntity.serverTick` 的三种情况，读 IF Souls 自己的 `ConfigSoulSurge`。
- `surge/FaceClaims`：每个维度一份 SavedData，面 → 绑定它的无线促速器；用来在主人区块未加载时也能拒绝重复绑定。各促速器自己的列表才是真相，加载时对账。
- `surge/BindRules`：绑定判定顺序（纯函数，有单测）。`surge/PhysicalSurge`：判断面上贴没贴原版促速器。
- `linker/SoulLinkerItem`：在 `onItemUseFirst` 里处理，所以点 IF 机器不会先开机器界面。
- `client/ClientGameEvents`：`AFTER_PARTICLES` 阶段画色块（1.21.1 的 `AFTER_TRANSLUCENT_BLOCKS` 拿不到 PoseStack），客户端 tick 冒粒子。

## 部署到 dt 的规矩（用户 ATM10 存档）

- 先确认游戏没开：`ssh dt 'pgrep -a -x java | grep -c "All the Mods 10"'`，非 0 就等用户退出，不要替换正在运行的实例的 jar。
- 先备份存档：`saves/正式测试档` 整个复制到实例里的 `eee-save-backups/正式测试档-<日期时间>-<说明>`，用 `diff -rq` 核对一致。约 7G，放后台跑并设超时。
- jar 经 `ssh dt 'cat > .../mods/.tmp && mv ...' < jar` 传过去，传完核对 sha1；替换旧版本时把旧 jar 挪走（不要删）。
- 这个实例里还有 EEE 项目和 SFM Wireless Extend 的 jar，别动它们。
- dt 上的依赖版本：IF Souls 1.10.7、Industrial Foregoing 3.6.39、Titanium 4.0.51、NeoForge 21.1.265（编译用 21.1.234）。

## 坑

- Gradle 在 GameTest 服务器起不来时也返回 0：只认日志里的 `All N required tests passed`；失败的测试在日志里是 `<测试名> failed at ...`。
- 放下的方块实体下一 tick 才 `onLoad`（才进灵魂网络），GameTest 里先空转两 tick 再碰网络。
- 容器代码往槽里叠加/取出部分物品时是原地改堆叠，不走 `onContentsChanged`；菜单槽覆盖了 `setChanged` 转发过去（有测试）。
- 单元测试也会加载整个模组，所以 `testRuntimeClasspath` 也要带上 IF Souls 等开发期依赖。
- 变异测试做法：逐条把规则改坏（字符串替换）→ 跑 `runGameTestServer` → 看对应测试名出现在 `failed at` 行 → `git checkout` 还原。改坏前先把工作区提交干净。

# IF Souls 内部机制（2026-12-10 反编译调研）

来源：用户本机 ATM10 实例（`~/.local/share/PrismLauncher/instances/All the Mods 10 - ATM10/minecraft/mods/`）里的
`industrial-foregoing-souls-1.21.1-1.10.7.jar`、`industrialforegoing-1.21-3.6.38.jar`、`titanium-1.21-4.0.43.jar`、
`soulplied_energistics-1.0.2.jar`，用 javap 读出。**dt 上用户实际在玩的实例版本可能不同，开工先核对**（SFM 项目踩过：本机 4.32、dt 上 4.34）。
包名前缀 `com.buuz135.industrialforegoingsouls`。

## 方块

只有三个：`soul_laser_base`（灵魂激光底座）、`soul_network_pipe`（灵魂管道）、`soul_surge`（灵魂促速器）。

## 促速器 `block.tile.SoulSurgeBlockEntity`

- `serverTick(Level, BlockPos, BlockState, SoulSurgeBlockEntity)`（public）。
- 目标：`pos.relative(state.getValue(FACING_ALL).getOpposite())`；需要方块状态 `ENABLED` 为真；必须在灵魂网络上（`NetworkManager.get(level).getElement(pos)` 为 null 就直接返回）。
- 有方块实体且有 ticker 的目标：每 tick 额外调用 `ConfigSoulSurge.ACCELERATION_TICK` 次 `ticker.tick(...)`。
- 没有方块实体的目标：以 `RANDOM_TICK_ACCELERATION_CHANCE` 的概率，额外调用 `BLOCK_ACCELERATION_TICK` 次 `BlockState.randomTick`。
- 目标格为空气：对格内 `LivingEntity` 额外调用 `ENTITIES_ACCELERATION_TICK` 次 `tick()`，跳过实体标签 `CANT_ACCELERATE`。
- 方块标签 `industrialforegoingsouls:cant_accelerate`（内含促速器自己），另有一个 `FORGE_CANT_ACCELERATE` 标签（内容未查）。
- 耗魂：`tickingTime <= 0` 时调用 `SoulNetwork.useSoul(level)` 扣 1 个魂，然后计时 `SOUL_TIME` tick；只在真加速时计时。
- `ConfigSoulSurge` 默认值（已核对字节码）：`SOUL_TIME=300`、`ACCELERATION_TICK=4`、`ENTITIES_ACCELERATION_TICK=4`、`BLOCK_ACCELERATION_TICK=4`、`RANDOM_TICK_ACCELERATION_CHANCE=0.03`。
- 外观：没有粒子代码；模型分多个连接状态（`soul_surge_side_connection_*`、`soul_surge_top_connection`、`soul_surge_off`），贴图 `soul_surge_animation.png` 带 `.mcmeta`，是动画贴图。

## 魂与网络

- 魂是 Titanium 方块网络里的一个整数：`block_network.SoulNetwork extends Network`，字段 `soulAmount`（NBT 键 `soulAmount`），由 Titanium 的 `NetworkManager` 存档。不是流体、物品或标准 capability。
- 网络容量 = 网络元素数 × `SOUL_AMOUNT_PER_PIPE=4`；促速器本身也是元素（`DefaultSoulNetworkElement`）。
- 运输 capability：`SoulCapabilities.BLOCK`，类型 `BlockCapability<ISoulHandler, Direction>`；`ISoulHandler` 有 `getSoulTanks / getSoulInTank / getTankCapacity / fill(int, Action) / drain(int, Action)`。灵魂管道每 tick 扫描相邻方块，有这个 cap 就和网络互倒。IF Souls 只给激光底座注册了它（`SLBSoulCap`）。
- 管道粒子：`SoulPipeBlock.animateTick` 按客户端配置 `IFSoulsClient.SOUL_PIPES_PARTICLES` 的概率冒 `ParticleTypes.SCULK_SOUL`。

## 产魂

灵魂激光底座插激光透镜，打底座下方 3×3 内的监守者（`EntityType.WARDEN` 或标签 `c:wardens`）：每次 `DAMAGE_PER_OPERATION=4` 点伤害、得 `SOULS_PER_OPERATION=2` 个魂，`MAX_PROGRESS=20` tick 一次，底座最多存 1350 个魂；`KILL_WARDEN` 默认关（血不够就停，不打死）。

## soulplied_energistics（AE2 联动，同作者，MIT）

新增 AE2 key 类型 `SoulAEKeyType` / `SoulKey`（显示名 "Warden Souls"）；给所有带 AE2 `GENERIC_INTERNAL_INV` 的方块（ME 接口）注册 `ISoulHandler`（容量 2^31-1）；有存储总线、导出总线策略（存储总线放在激光底座顶面可把魂抽进 ME）。没有 mixin。

## 许可

IF Souls：MIT；soulplied_energistics：MIT；Industrial Foregoing：MIT（jar 里写的）；Titanium：LGPL（只作外部依赖，不打包）。

## 对无线版的含义

- 无线促速器自己复刻 `serverTick` 的加速逻辑即可：对每个生效的绑定面，取目标的方块实体和 ticker 额外调用 4 次（以及随机刻、实体两种情况，跟原版一致），按绑定面各自计时扣魂。
- 自己作为灵魂网络元素接入管道网络（参照 `DefaultSoulNetworkElement` / 原版促速器怎么注册进 `NetworkManager`）。
- 不需要 mixin；需要编译依赖 IF Souls 和 Titanium（以及 IF，如果用到）。
- 判断「面上有实体促速器」：机器在该面方向相邻的那一格 `surgePos = machinePos.relative(face)` 是 `soul_surge`，且 `surgePos.relative(surgeState.getValue(FACING_ALL).getOpposite())` 等于 `machinePos`（即它确实在加速这台机器）。

## 能支持哪些版本（2026-12-11 调研）

IF Souls 只有两条线（Modrinth、CurseForge、GitHub 分支一致）：**1.21.1 NeoForge**（1.10.x，2026-01 最后更新）和 **1.20.1 Forge**（1.0.9，2024-08 最后更新）。没有 26.x，所以 26.1.2 做不了。

1.20.1 Forge 版（`industrial-foregoing-souls-1.20.1-1.0.9.jar`，Modrinth 版本 id `hqextuN2`；配套 Titanium 1.20.1-3.8.37 `Hiz07O4L`、Industrial Foregoing 1.20.1-3.5.28 `5AvbNHYU`）与 1.21.1 的差别：

- **魂不在网络里**：`SoulNetwork` 没有 `soulAmount` / `useSoul` / `addSouls`，只有 `getSoulLaserDrills()`（网络上的灵魂激光底座元素列表，`update()` 时才从队列登记，可能晚一拍、也可能残留已拆的）。原版促速器 `tickingTime <= 0` 时遍历这些底座，找到 `getSoulAmount() > 0` 的调 `useSoul()`（无参）扣 1 个魂。无线版要照这个改扣魂来源；网络容量、管道搬魂这些 1.21 的概念在 1.20.1 不存在。
- `INetworkDirectionalConnection.canConnect(BlockState, Direction)` 两参数（1.21 是四参数）。
- `SOUL_SURGE_BLOCK` 等是 `Pair<RegistryObject<Block>, RegistryObject<BlockEntityType<?>>>`。
- `SoulTags.Blocks.FORGE_CANT_ACCELERATE` 指向 `forge:tick_acceleration_disallowed`；数据目录用复数（`tags/blocks`、`recipes`、`loot_tables`、`structures`）。
- 加速逻辑、`ConfigSoulSurge` 默认值、`DefaultSoulNetworkElement` 及其 ID、网络元素生命周期都相同（1.20.1 的 `onLoad` 把加元素延迟到下一 tick）。
- 反编译产物在 `/tmp/ifsw-120/`（临时，重启会丢）。SFM 的 `mc/1.20.1` 分支是现成的构建模板（MDG Legacy `net.neoforged.moddev.legacyforge`、Forge 47.4.10、Java 17）。

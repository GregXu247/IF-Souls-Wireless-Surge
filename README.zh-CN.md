[English](README.md) | **简体中文**

<img src="src/main/resources/logo.png" width="128" align="right" alt="logo">

# IF Souls Wireless Surge（无线灵魂促速器）

[工业先锋：灵魂（Industrial Foregoing Souls）](https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing-Souls)
的非官方附属模组：**无线灵魂促速器**，不用再给每台机器贴灵魂促速器，远程就能加速。

## 功能

- **无线灵魂促速器**：像原版促速器一样接在灵魂管道网络上，往里放灵魂促速器；放几个就能绑几个机器面，最多 64 个。
- **效果和贴上去一样**：绑定的面等同于在那个面上贴了一个灵魂促速器，额外刻数、耗魂速度都相同（魂从灵魂网络扣），读的是 IF Souls 自己的配置。同一台机器的几个面可以叠加，最多 6 个。
- **灵魂链接器**：潜行右键无线促速器选中它，再右键机器的某个面绑定，再点一次解绑。Ctrl+右键一次绑定这台机器所有能绑的面，再按一次全部解绑。
- **规则**：一个面只能被一台无线促速器绑定；同一个面上贴着实体促速器时以实体为准，无线那个暂停、不耗魂，拆掉后自动恢复；取出促速器时先解最后绑的面；只能绑同一维度，默认 32 格以内；目标区块未加载就暂停，不会强制加载区块。
- **看得见**：手持链接器时，绑定的面会染色：紫色＝在加速，红色＝被实体促速器挡住，灰色＝暂停（没魂、超距离、没东西可加速）。在加速的面会冒出一点灵魂粒子。
- 促速器之间不能互相加速（IF Souls 的 `cant_accelerate` 与 `c:tick_acceleration_disallowed` 标签）。

## 合成

- **无线灵魂促速器**：上排 3 个末地水晶，中排末影之眼、下界之星、末影之眼，下排正中一个灵魂促速器。
- **灵魂链接器**：末影珍珠、幽匿块、铁锭斜着排一条。

## 配置

`ifsouls_wireless_surge-server.toml`：`wirelessSurge.range`（1～256，默认 32）。加速强度和耗魂速度跟随 IF Souls 的灵魂促速器配置。

## 版本

| Minecraft | 加载器 | Industrial Foregoing Souls | 魂从哪来 |
|---|---|---|---|
| 1.21.1 | NeoForge | 1.10.7 及以上 | 灵魂网络的公共魂池（管道供魂，比如经 Soulplied Energistics 从 ME 接口取） |
| 1.20.1 | Forge | 1.0.9 | 网络上的灵魂激光底座，和原版促速器一样 |

另外需要 IF Souls 依赖的 Industrial Foregoing、Titanium。

## 许可

MIT。Industrial Foregoing Souls、Industrial Foregoing、Titanium 是独立模组，不随本模组打包。

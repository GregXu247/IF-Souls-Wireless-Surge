**English** | [简体中文](README.zh-CN.md)

<img src="src/main/resources/logo.png" width="128" align="right" alt="logo">

# IF Souls Wireless Surge

An unofficial addon for [Industrial Foregoing Souls](https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing-Souls):
a **Wireless Soul Surge** that accelerates machines from a distance, so you no longer have to stick a
Soul Surge onto every machine.

## Features

- **Wireless Soul Surge.** Connect it to a soul pipe network like any surge and put Soul Surges into it.
  Each installed Soul Surge lets it bind one machine face, up to 64.
- **Same effect as a physical surge.** A bound face behaves exactly like a Soul Surge placed on that face:
  same extra ticks, same soul cost (taken from the soul network), read from IF Souls' own config. Faces of
  one machine stack, up to six.
- **Soul Linker.** Sneak-right-click a Wireless Soul Surge to select it, then right-click a machine face to
  bind it (again to unbind). Ctrl-right-click binds every free face of the machine at once; a second
  ctrl-click clears them.
- **Fair rules.** A face can belong to only one wireless surge. A physical Soul Surge on the same face takes
  priority: the wireless binding pauses and costs nothing until it is removed. Taking Soul Surges out drops
  the newest bindings first. Same dimension only, 32 blocks by default; unloaded targets pause, chunks are
  never force-loaded.
- **See what is going on.** While holding the linker, bound faces are tinted: purple = accelerating,
  red = a physical surge has priority, grey = paused (no souls, out of range, nothing to accelerate).
  Accelerated faces give off a faint wisp of sculk souls.
- Surges cannot accelerate each other (IF Souls' `cant_accelerate` and `c:tick_acceleration_disallowed`).

## Recipes

- **Wireless Soul Surge:** 3 End Crystals on top, Eye of Ender / Nether Star / Eye of Ender in the middle,
  a Soul Surge at the bottom centre.
- **Soul Linker:** Ender Pearl, Sculk and an Iron Ingot in a diagonal line.

## Config

`ifsouls_wireless_surge-server.toml`: `wirelessSurge.range` (1–256, default 32). Acceleration strength and
soul cost follow IF Souls' Soul Surge config.

## Versions

| Minecraft | Loader | Industrial Foregoing Souls | Souls come from |
|---|---|---|---|
| 1.21.1 | NeoForge | 1.10.7+ | the soul network's shared pool (fed by pipes, e.g. from an ME Interface via Soulplied Energistics) |
| 1.20.1 | Forge | 1.0.9 | the Soul Laser Bases on the network, as for the original surge |

Industrial Foregoing and Titanium are needed too (IF Souls requires them).

## Building

Branches: `main` = 1.21.1 NeoForge, `mc/1.20.1` = 1.20.1 Forge. `./gradlew build` builds the jar; `./gradlew runGameTestServer` runs the in-game tests against the real
IF Souls (success is the log line `All N required tests passed`).

## License

MIT. Industrial Foregoing Souls, Industrial Foregoing and Titanium are separate mods and are not bundled.

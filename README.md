# Better Client

[![CurseForge](https://img.shields.io/badge/CurseForge-f16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/better-client)
[![Modrinth](https://img.shields.io/badge/Modrinth-1bd96a?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/better-client-enc)

**Better Client** is a **_client-side_** quality-of-life Minecraft mod for **Fabric** and **NeoForge** designed to improve both singleplayer and multiplayer server experiences without requiring server-side installation.

All available features are documented on the **[Wiki](https://euphony.gitbook.io/better-client/)**.

## Supported Versions & Branches

All actively maintained Minecraft versions are managed in this repository (see [docs/versioning.md](docs/versioning.md) for full details):

| Minecraft Version | Branch | Java | Loaders | Status |
| --- | --- | --- | --- | --- |
| `26.3` | `master` | Java 25 | Fabric, NeoForge | Active (Primary) |
| `26.1`–`26.1.2` | `mc-26.1.2` | Java 25 | Fabric, NeoForge | Active |
| `1.21.1` | `mc-1.21.1` | Java 21 | Fabric, NeoForge | Active (without Bundle Panel) |

> Versions 1.21.2 through 1.21.10 are no longer maintained and are not recommended due to known performance issues.

## Configuration & Dependencies

- Almost every feature can be toggled and customized individually.
- Install **[YetAnotherConfigLib (YACL)](https://modrinth.com/mod/yacl)** to configure all options visually in-game (optional, strongly recommended).
- Configuration is also stored in `config/better_client/client.json` for direct editing.
- On Fabric, install **Mod Menu** (or **Catalogue** + **Menulogue**) alongside YACL to open the config screen from the mods list.

## Development & Building

- This branch (`mc-1.21.1`) targets **Minecraft 1.21.1** on **Java 21** (Architectury multi-loader layout: `common`, `fabric`, `neoforge`, with no Architectury API runtime dependency).
- Compile all modules and run unit tests:

```bash
./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava :common:test
```

This mod is actively maintained! Join the [Discord](https://discord.gg/J2TwHucyzk) to share feedback or report issues.

## Acknowledgements

- *New Item Marker* is based on [GlowPick](https://github.com/choc422/GlowPick) by choco422, licensed under the MIT License. Copyright (c) 2026 Choco422.
- *Mounted Bars* is inspired by [Leave My Bars Alone](https://github.com/Fuzss/leave-my-bars-alone) by Fuzss, licensed under the Mozilla Public License 2.0.

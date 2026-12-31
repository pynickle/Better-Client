## [1.13.2](https://github.com/pynickle/Better-Client/compare/v1.13.1...v1.13.2) (2026-12-31)

### 🐛 Bug Fixes

* **trading-hud:** gate non-vanilla merchants and unsafe held items ([ec1e177](https://github.com/pynickle/Better-Client/commit/ec1e1772fc4cf54b0eae50c71554e8d262152c7b))

## [1.13.1](https://github.com/pynickle/Better-Client/compare/v1.13.0...v1.13.1) (2026-12-24)

### ⚡ Performance Improvements

* **chat:** bulk-clear stacked wrapped lines with early exit ([10f908d](https://github.com/pynickle/Better-Client/commit/10f908dcb00554319131ff07bc6066195ce20d70)), closes [#29](https://github.com/pynickle/Better-Client/issues/29)
* **items:** read axolotl bucket variant without copying entity NBT ([4b11e49](https://github.com/pynickle/Better-Client/commit/4b11e49803d4aa4b124ee692704621d9a2f1df45)), closes [#32](https://github.com/pynickle/Better-Client/issues/32)
* **potion-bar:** cache visible entries and avoid per-frame allocations ([ce21eb1](https://github.com/pynickle/Better-Client/commit/ce21eb13d99c74fcf618ae4d5e73c6158aecfeea)), closes [#25](https://github.com/pynickle/Better-Client/issues/25)
* **trading-hud:** cache trading HUD layout and avoid duplicate caption measurement ([740433d](https://github.com/pynickle/Better-Client/commit/740433d3d015634fd69b579356cc8d1489538b3f)), closes [#24](https://github.com/pynickle/Better-Client/issues/24)
* **world:** stream world play-time extraction from statistics JSON ([a5075ff](https://github.com/pynickle/Better-Client/commit/a5075ff40149508bdb672dba70835b86a7dd8da2)), closes [#27](https://github.com/pynickle/Better-Client/issues/27)

## [1.13.0](https://github.com/pynickle/Better-Client/compare/v1.12.2...v1.13.0) (2026-12-23)

### ✨ Features

* **chat:** add non-destructive message stacking ([729dd97](https://github.com/pynickle/Better-Client/commit/729dd9759e4cf77f94b84a67a749c37131b1268c))

### 🐛 Bug Fixes

* **chat:** address code review findings on message stacking ([5896918](https://github.com/pynickle/Better-Client/commit/589691855ee74ea12260f2218b0ca1d48388aa5e))

## [1.12.2](https://github.com/pynickle/Better-Client/compare/v1.12.1...v1.12.2) (2026-12-14)

### 🐛 Bug Fixes

* **biome-title:** follow the world's cave biome tag ([2bbff33](https://github.com/pynickle/Better-Client/commit/2bbff3335ee6dbe49890a780db76d027bd1e509e))
* **biome-title:** show surface titles while walking ([3817454](https://github.com/pynickle/Better-Client/commit/381745479625da66cba798a9af3ddbc7c9926759))
* **chat:** enable mention autocomplete for published LAN hosts ([d09d19b](https://github.com/pynickle/Better-Client/commit/d09d19b7453f76c7aba0a3f7fbe44339f9b45afd))
* **chat:** prevent mention color from leaking into trailing text ([1d3d311](https://github.com/pynickle/Better-Client/commit/1d3d31178bcf08fe58eca9d77c444c3967a3df43))
* **fabric:** include common source set in dev mod ([813a865](https://github.com/pynickle/Better-Client/commit/813a8656aa232cad036162749b5fed9634337384))

## [1.12.1](https://github.com/pynickle/Better-Client/compare/v1.12.0...v1.12.1) (2026-12-09)

### 🐛 Bug Fixes

* **client:** defer tutorial skip until game load completes ([f1e6116](https://github.com/pynickle/Better-Client/commit/f1e611690e1e607f484db33e969afa75dd195604)), closes [#20](https://github.com/pynickle/Better-Client/issues/20)
* **mixin:** redirect LevelSummary.getInfo in WorldListEntry.render on 1.21.1 ([9d319f1](https://github.com/pynickle/Better-Client/commit/9d319f1d5512962f73af58c8e3f6f474109b81a5))

### 🔧 Miscellaneous Changes

* **build:** bump Gradle wrapper to 8.14.8 ([9a0d4f1](https://github.com/pynickle/Better-Client/commit/9a0d4f1dc6ef7d22b98adf9c810894b60ce6b259))

## [1.12.0](https://github.com/pynickle/Better-Client/compare/v1.11.0...v1.12.0) (2026-12-09)

### ✨ Features

* **screen:** hide ambient status effect HUD icons and particles ([94bd7d0](https://github.com/pynickle/Better-Client/commit/94bd7d01d186bdb03467588cd9ae3e31ceed3f19))

### 📚 Documentation

* **versioning:** update Gradle 9 branches to 9.9.3 ([cd6e551](https://github.com/pynickle/Better-Client/commit/cd6e551b37d0d90fec3432c2f61bb59f88a74d11))

## [1.11.0](https://github.com/pynickle/Better-Client/compare/v1.10.2...v1.11.0) (2026-12-06)

### ✨ Features

* migrate 26.3 codebase and features to Minecraft 1.21.1 ([6110fbd](https://github.com/pynickle/Better-Client/commit/6110fbd290ba5544492f904115301d544c81cfc3))

### 👷 CI/CD

* **release:** mark Modrinth releases as client_only ([d5dda6c](https://github.com/pynickle/Better-Client/commit/d5dda6cd27b22f72a051455028cfc9d2afbcf7a1))

## [1.10.2](https://github.com/pynickle/Better-Client/compare/v1.10.1...v1.10.2) (2026-07-18)

## [1.10.1](https://github.com/pynickle/Better-Client/compare/v1.10.0...v1.10.1) (2026-06-16)

### 🐛 Bug Fixes

* fix keybind resetting issue ([ddd2159](https://github.com/pynickle/Better-Client/commit/ddd2159eded38d6d372b8a529c5a97df48aa3653))

### 🔧 Miscellaneous Changes

* update deps [skip ci] ([333e3d4](https://github.com/pynickle/Better-Client/commit/333e3d4a985406067629e1163ee41ecc13d8af78))

## [1.10.0](https://github.com/pynickle/Better-Client/compare/v1.9.0...v1.10.0) (2026-05-09)

### ✨ Features

* backport bundle up to 1.21.1 ([59d24f2](https://github.com/pynickle/Better-Client/commit/59d24f2b725161064b11a505df12e33f2c026a83))

## [1.9.0](https://github.com/pynickle/Better-Client/compare/v1.8.0...v1.9.0) (2026-04-22)

### ✨ Features

* backport merchant features to 1.21.1 ([a4246db](https://github.com/pynickle/Better-Client/commit/a4246db07077f81f8e3c2abe9eb2a1048076a1dc))

## [1.8.0](https://github.com/pynickle/Better-Client/compare/v1.7.0...v1.8.0) (2026-04-18)

### ✨ Features

* backport no experimental warning ([b99fed3](https://github.com/pynickle/Better-Client/commit/b99fed39eccebdf5326f90800c519785bb546f8f))

### 🔧 Miscellaneous Changes

* fix build error ([1e03dea](https://github.com/pynickle/Better-Client/commit/1e03dea67e26de1b14c6ba4b92d2974a7fdbbe85))
* update deps ([ef05152](https://github.com/pynickle/Better-Client/commit/ef051524e18b49f7ac1de1ad3edd2f26fb2e7ee3))
* update deps [skip ci] ([313cb40](https://github.com/pynickle/Better-Client/commit/313cb40cfc6d2eafd9ab4c73201a3837421c98d0))

## [1.7.0](https://github.com/pynickle/Better-Client/compare/v1.6.0...v1.7.0) (2026-04-06)

### ✨ Features

* add auto skip tutorial ([a4791e1](https://github.com/pynickle/Better-Client/commit/a4791e1b0b756e2f937ac337d0c01a97de45e603))

## [1.6.0](https://github.com/pynickle/Better-Client/compare/v1.5.0...v1.6.0) (2025-11-27)

### ✨ Features

* add scaffolding support for faster climbing ([199a099](https://github.com/pynickle/Better-Client/commit/199a09968035aea4b9cabcca44f2c840c6bbccbe))

## [1.5.0](https://github.com/pynickle/Better-Client/compare/v1.4.2...v1.5.0) (2025-11-21)

### ✨ Features

* port chat formatter to 1.21.1 ([38e1865](https://github.com/pynickle/Better-Client/commit/38e18658fdde8eaece35584a92df29d22896a22c))

### 🐛 Bug Fixes

* trigger release ([868f3de](https://github.com/pynickle/Better-Client/commit/868f3de771a3dd4c5d58688c628cf5d82a43b129))

### 💄 Style Improvements

* improve code ([6ac8f1d](https://github.com/pynickle/Better-Client/commit/6ac8f1d95830f839a2de846295009665f20421b9))

### 🔧 Miscellaneous Changes

* **release:** 1.5.0 [skip ci] ([fb9639b](https://github.com/pynickle/Better-Client/commit/fb9639b0bd118ac1f05a37b3dae2fecedf9205b5))

## [1.5.0](https://github.com/pynickle/Better-Client/compare/v1.4.2...v1.5.0) (2025-11-21)

### ✨ Features

* port chat formatter to 1.21.1 ([38e1865](https://github.com/pynickle/Better-Client/commit/38e18658fdde8eaece35584a92df29d22896a22c))

### 💄 Style Improvements

* improve code ([6ac8f1d](https://github.com/pynickle/Better-Client/commit/6ac8f1d95830f839a2de846295009665f20421b9))

## [1.4.2](https://github.com/pynickle/Better-Client/compare/v1.4.1...v1.4.2) (2025-11-18)

### 🚀 Improvements

* use new logo for mod ([4376f00](https://github.com/pynickle/Better-Client/commit/4376f00dabd40ff10478bb56b478648134a92470))
* use tick box for boolean options ([844722e](https://github.com/pynickle/Better-Client/commit/844722edadbf4d915a2c3436938540fb6d3e3706))

## [1.4.1](https://github.com/pynickle/Better-Client/compare/v1.4.0...v1.4.1) (2025-11-12)

### 🔧 Miscellaneous Changes

* update architectury loom ([1a4d25e](https://github.com/pynickle/Better-Client/commit/1a4d25e67d842a572f36b5163e12ce9834b0e092))

### 🚀 Improvements

* improve the translation (sync with 1.21.9/10) ([3d29256](https://github.com/pynickle/Better-Client/commit/3d29256d63867055751d0049a188f344fd5aa618))

## [1.4.0](https://github.com/pynickle/Better-Client/compare/v1.3.2...v1.4.0) (2025-10-25)

### ✨ Features

* Port book scroll to 1.21.1 ([5acd7b6](https://github.com/pynickle/Better-Client/commit/5acd7b647405b7eddcd53e8bcafb3566a70c4fc9))

### 🔧 Miscellaneous Changes

* change publish branch to mc-1.21.1 ([8d0461b](https://github.com/pynickle/Better-Client/commit/8d0461b5d7112bcfa7870fe069fc38ce90e64a44))

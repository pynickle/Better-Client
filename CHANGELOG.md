## [9.8.3](https://github.com/pynickle/Better-Client/compare/v9.8.2...v9.8.3) (2026-12-31)

### 🐛 Bug Fixes

* **bundle-panel:** end scrollbar drag when the screen misses a release ([c333a50](https://github.com/pynickle/Better-Client/commit/c333a50c9df1a2b545846dd299215faf3d4003cf)), closes [#26](https://github.com/pynickle/Better-Client/issues/26)

### ⚡ Performance Improvements

* **bundle-panel:** avoid per-frame input polling and redundant effect and slot checks ([509f223](https://github.com/pynickle/Better-Client/commit/509f223d8ca77c462048d8a860863b305b3d1f18)), closes [#26](https://github.com/pynickle/Better-Client/issues/26)

## [9.8.2](https://github.com/pynickle/Better-Client/compare/v9.8.1...v9.8.2) (2026-12-31)

### 🐛 Bug Fixes

* **trading-hud:** gate non-vanilla merchants and unsafe held items ([55824c4](https://github.com/pynickle/Better-Client/commit/55824c495ccd73d6f4e8b9b9e45022a0e15ec7a3))

## [9.8.1](https://github.com/pynickle/Better-Client/compare/v9.8.0...v9.8.1) (2026-12-24)

### ⚡ Performance Improvements

* **chat:** bulk-clear stacked wrapped lines with early exit ([5e0a70b](https://github.com/pynickle/Better-Client/commit/5e0a70b51eecaf877c48d9d9f9fc99ca4cd97505)), closes [#29](https://github.com/pynickle/Better-Client/issues/29)
* **potion-bar:** cache visible entries and avoid per-frame allocations ([c37bda1](https://github.com/pynickle/Better-Client/commit/c37bda190da5ab328342558ef5935f04956e8cef)), closes [#25](https://github.com/pynickle/Better-Client/issues/25)
* **trading-hud:** cache trading HUD layout and avoid duplicate caption measurement ([d9aedae](https://github.com/pynickle/Better-Client/commit/d9aedaed4c599498c23e5e70f7dfcd8f031e13c1)), closes [#24](https://github.com/pynickle/Better-Client/issues/24)
* **world:** stream world play-time extraction from statistics JSON ([474b56e](https://github.com/pynickle/Better-Client/commit/474b56e0797eb398e93e7dde5c553e4997aa1d99)), closes [#27](https://github.com/pynickle/Better-Client/issues/27)

## [9.8.0](https://github.com/pynickle/Better-Client/compare/v9.7.0...v9.8.0) (2026-12-23)

### ✨ Features

* **chat:** add non-destructive message stacking ([019cee3](https://github.com/pynickle/Better-Client/commit/019cee34726c8970a8bde35888a2589b4765e03f))

### 🐛 Bug Fixes

* **chat:** address code review findings on message stacking ([f54c273](https://github.com/pynickle/Better-Client/commit/f54c273980d8b422275986be1940b52177ddf3d9))

## [9.7.0](https://github.com/pynickle/Better-Client/compare/v9.6.1...v9.7.0) (2026-12-14)

### ✨ Features

* **bundle-panel:** add in-panel view toggle, empty slot hover, and snapshot caching ([8f6b2ab](https://github.com/pynickle/Better-Client/commit/8f6b2abecc44ce345493a316af7763ad07f3ad5e))

### 🐛 Bug Fixes

* **biome-title:** follow the world's cave biome tag ([24cb8ed](https://github.com/pynickle/Better-Client/commit/24cb8ed94d0ac8535904ed8be9285d3530d95360))
* **biome-title:** show surface titles while walking ([3ef4244](https://github.com/pynickle/Better-Client/commit/3ef424455c681e75b925a4f6b9f620137f87cb29))
* **bundle-panel:** hide groups without matching items during search ([ce84f0d](https://github.com/pynickle/Better-Client/commit/ce84f0d6e82820a73adc36f960c35eedb1b3aea5))
* **chat:** enable mention autocomplete for published LAN hosts ([4a36627](https://github.com/pynickle/Better-Client/commit/4a36627d1dc2976565b552c709e43f237e3bfbc3))
* **chat:** prevent mention color from leaking into trailing text ([47caf71](https://github.com/pynickle/Better-Client/commit/47caf71a3ac87a735f97256b036e6af78aa72330))

## [9.6.1](https://github.com/pynickle/Better-Client/compare/v9.6.0...v9.6.1) (2026-12-09)

### 🐛 Bug Fixes

* **client:** defer tutorial skip until game load completes ([2a86003](https://github.com/pynickle/Better-Client/commit/2a860030c379d1baa0f5b3ae31d4f3d5a891ca38)), closes [#20](https://github.com/pynickle/Better-Client/issues/20)

## [9.6.0](https://github.com/pynickle/Better-Client/compare/v9.5.0...v9.6.0) (2026-12-09)

### ✨ Features

* **screen:** hide ambient status effect HUD icons and particles ([55a6261](https://github.com/pynickle/Better-Client/commit/55a6261da08db9b9447af0689edfc188771eca63))

### 📚 Documentation

* add multi-version maintenance guide and update README for 26.1.2 ([97bc3bc](https://github.com/pynickle/Better-Client/commit/97bc3bc6c2d812fca87f995732291b4bf64514b0))

### 📦 Build System

* **gradle:** upgrade Gradle wrapper to 9.9.3 ([326a6ab](https://github.com/pynickle/Better-Client/commit/326a6ab91df60eff7cd29a4605d4dfc2c464d557))

### 👷 CI/CD

* **release:** mark Modrinth releases as client_only ([ffdf76f](https://github.com/pynickle/Better-Client/commit/ffdf76f16fc81d549e43f6cff243b7165f995308))

## [9.5.0](https://github.com/pynickle/Better-Client/compare/v9.4.1...v9.5.0) (2026-12-06)

### ✨ Features

* migrate 26.3 codebase and features to Minecraft 26.1.2 ([8ca4301](https://github.com/pynickle/Better-Client/commit/8ca4301849f168e3827a5d94d4b49a033d5b47a1))

## [9.4.1](https://github.com/pynickle/Better-Client/compare/v9.4.0...v9.4.1) (2026-06-16)

### 🐛 Bug Fixes

* fix keybind resetting issue ([ace1e79](https://github.com/pynickle/Better-Client/commit/ace1e79e70ec8c06cd186c4e40e75efe76c34133))

## [9.4.0](https://github.com/pynickle/Better-Client/compare/v9.3.4...v9.4.0) (2026-05-16)

### ✨ Features

* add potion bar ([192cac7](https://github.com/pynickle/Better-Client/commit/192cac7194b4a76eb7fefd7fc956fb5251e541de))

### 💄 Style Improvements

* improve code style ([c4efb35](https://github.com/pynickle/Better-Client/commit/c4efb35db1384909cd94781cee09e810f57c18c5))

### 🔧 Miscellaneous Changes

* update deps ([a91aad6](https://github.com/pynickle/Better-Client/commit/a91aad68413bc1fafb4618430afab8248b995907))

## [9.3.4](https://github.com/pynickle/Better-Client/compare/v9.3.3...v9.3.4) (2026-05-06)

### 🐛 Bug Fixes

* fix [#13](https://github.com/pynickle/Better-Client/issues/13) ([c579fdb](https://github.com/pynickle/Better-Client/commit/c579fdb786a48386b34cd1690d8d3d505c310984))

## [9.3.3](https://github.com/pynickle/Better-Client/compare/v9.3.2...v9.3.3) (2026-05-03)

### 🐛 Bug Fixes

* fix [#12](https://github.com/pynickle/Better-Client/issues/12) ([033913f](https://github.com/pynickle/Better-Client/commit/033913f098e45b6b097ecebd3a242b0bb26d19aa))

## [9.3.2](https://github.com/pynickle/Better-Client/compare/v9.3.1...v9.3.2) (2026-04-22)

### 🐛 Bug Fixes

* render incorrectly when rendering only real cost option is disabled ([75cd01e](https://github.com/pynickle/Better-Client/commit/75cd01eca3ea11553ce1f522f76c9ee8bc273af6))

### 📚 Documentation

* remove agents md ([b3b5a83](https://github.com/pynickle/Better-Client/commit/b3b5a83c14bcdd6b5f21ceefce0f00f292e96478))

### 🔧 Miscellaneous Changes

* update deps ([f791a5a](https://github.com/pynickle/Better-Client/commit/f791a5a79d6e014ced2e2411c226651bd4229b44))
* update deps ([17d1d7a](https://github.com/pynickle/Better-Client/commit/17d1d7a99a836d2afe46a55d54ca31e6bf2d6196))

### 🚀 Improvements

* change default config for trading hud pos ([4e40602](https://github.com/pynickle/Better-Client/commit/4e40602a400b985a43d5f079729be8f221df1c24))

## [9.3.1](https://github.com/pynickle/Better-Client/compare/v9.3.0...v9.3.1) (2026-04-10)

### 🐛 Bug Fixes

* fix world icon update performance issue and working strategy ([05011a8](https://github.com/pynickle/Better-Client/commit/05011a8689042738ccd2916a39627cb819bc4c31))
* fix wrong chat fading ([9189243](https://github.com/pynickle/Better-Client/commit/91892434a87d008270405a403047ac7f562b402b))

### ⚡ Performance Improvements

* performance improvements ([75f6426](https://github.com/pynickle/Better-Client/commit/75f6426fe20211b4b64519a459e6997dd83122e4))

## [9.3.0](https://github.com/pynickle/Better-Client/compare/v9.2.1...v9.3.0) (2026-04-10)

### ✨ Features

* add chat mention ([18e4d76](https://github.com/pynickle/Better-Client/commit/18e4d76993df9033837522db397e529cc1cc70e7))

### 🔧 Miscellaneous Changes

* fix ([f718433](https://github.com/pynickle/Better-Client/commit/f718433e0a54f6d47eb6eb5d2030a3121226f84d))
* fix build ([54c15af](https://github.com/pynickle/Better-Client/commit/54c15af00f3de84ee6cc7d02b4929598eb53f7ea))

## [9.2.1](https://github.com/pynickle/Better-Client/compare/v9.2.0...v9.2.1) (2026-04-07)

### 🐛 Bug Fixes

* fix missing configuration constraints ([0266a78](https://github.com/pynickle/Better-Client/commit/0266a78be595d3d3ad87cbcfe9ff4451527f7a5d))

## [9.2.0](https://github.com/pynickle/Better-Client/compare/v9.1.0...v9.2.0) (2026-04-06)

### ✨ Features

* add auto skip tutorial ([92e9f3d](https://github.com/pynickle/Better-Client/commit/92e9f3ddbdeb0f490ce244691ad3809d7b98ad51))

## [9.1.0](https://github.com/pynickle/Better-Client/compare/v9.0.0...v9.1.0) (2026-04-04)

### ✨ Features

* add persistent chat history storage and restoration(each world apart), add chat separators ([d0213b3](https://github.com/pynickle/Better-Client/commit/d0213b33035d6da1307ff5e798ac4d1697fb69d5))

### 🔧 Miscellaneous Changes

* update release config ([86d87c4](https://github.com/pynickle/Better-Client/commit/86d87c44a81ebf230319ae55d922c78c99102d3d))

## [9.0.0](https://github.com/pynickle/Better-Client/compare/v8.4.1...v9.0.0) (2026-04-02)

### ⚠ BREAKING CHANGES

* port to 26.1

### ✨ Features

* port to 26.1 and remove reliance on architectury api ([f8bcd10](https://github.com/pynickle/Better-Client/commit/f8bcd101111e2c1fb3549327cfb64d2a3dee116b))

### 🔧 Miscellaneous Changes

* prepare for 26.1 ([97a0f57](https://github.com/pynickle/Better-Client/commit/97a0f5712f85f781263f200da855bccaa0dca984))
* update workflow ([ddbd74f](https://github.com/pynickle/Better-Client/commit/ddbd74f86caaf61a12027fd608799f78be5bef88))

## [8.4.1](https://github.com/pynickle/Better-Client/compare/v8.4.0...v8.4.1) (2026-03-13)

### 🐛 Bug Fixes

* fix crash ([09de5c1](https://github.com/pynickle/Better-Client/commit/09de5c1f3e124578f8265bfc9c94f08ec0277021))

## [8.4.0](https://github.com/pynickle/Better-Client/compare/v8.3.0...v8.4.0) (2026-03-11)

### ✨ Features

* add dropped glowing ender eye ([696c0e3](https://github.com/pynickle/Better-Client/commit/696c0e3fc288018b83f99596eb331b6266faa8be))

## [8.3.0](https://github.com/pynickle/Better-Client/compare/v8.2.1...v8.3.0) (2026-03-10)

### ✨ Features

* add durability tooltip style config ([2677527](https://github.com/pynickle/Better-Client/commit/2677527495d91eca80b4722909db5ac48dc05759))

### 🚀 Improvements

* improve enum config value display ([9c142d5](https://github.com/pynickle/Better-Client/commit/9c142d5fdf4b5ad386858bc8980783142c8cbd46))

## [8.2.1](https://github.com/pynickle/Better-Client/compare/v8.2.0...v8.2.1) (2026-02-09)

### 🐛 Bug Fixes

* fix wrong group name ([4514f59](https://github.com/pynickle/Better-Client/commit/4514f5990fd32c2cbfd0e450e7582943e5fbbfd5))

## [8.2.0](https://github.com/pynickle/Better-Client/compare/v8.1.0...v8.2.0) (2026-01-28)

### ✨ Features

* add biome title for only first entry ([92caa82](https://github.com/pynickle/Better-Client/commit/92caa82046843f507dc5c3667841323f3ef8f06b))

### 💄 Style Improvements

* standardize portions of the code ([f4d47cf](https://github.com/pynickle/Better-Client/commit/f4d47cf3da68801c319639d6ba2826a2a797b73b))

### 🔧 Miscellaneous Changes

* fix build issue ([51fa6e5](https://github.com/pynickle/Better-Client/commit/51fa6e59e852e15198b39c5416b759b32315fe29))

## [8.1.0](https://github.com/pynickle/Better-Client/compare/v8.0.0...v8.1.0) (2025-12-31)

### ✨ Features

* reimplement the image for config ([8ff2aec](https://github.com/pynickle/Better-Client/commit/8ff2aecfa4dde1b69b5c8e09f49e689d0a0ff37e))

### 🐛 Bug Fixes

* fix fabric code in common ([af8a95c](https://github.com/pynickle/Better-Client/commit/af8a95c311c3dc1f03a800ba87795f1da4c5c642))

## [8.0.0](https://github.com/pynickle/Better-Client/compare/v7.12.0...v8.0.0) (2025-12-16)

### ⚠ BREAKING CHANGES

* Port to 1.21.11

### ✨ Features

* port to 1.21.11 ([e9904d6](https://github.com/pynickle/Better-Client/commit/e9904d63574d55a001a7b51f0e8bd912830189fc))

### 🐛 Bug Fixes

* remove unused accesswideners ([9a84198](https://github.com/pynickle/Better-Client/commit/9a841981d403adac3cefdf30ecc1962de28f9d53))

## [7.12.0](https://github.com/pynickle/Better-Client/compare/v7.11.1...v7.12.0) (2025-12-09)

### ✨ Features

* add client weather ([90d772b](https://github.com/pynickle/Better-Client/commit/90d772b9b41f60d43e1280fcc207a76f8e31fb9c))

### 🐛 Bug Fixes

* just mistake ([4b64b53](https://github.com/pynickle/Better-Client/commit/4b64b53317849508b25fc29f81d8b8827a2c4187))

## [7.11.1](https://github.com/pynickle/Better-Client/compare/v7.11.0...v7.11.1) (2025-12-06)

### 🚀 Improvements

* improve config description ([76fec1d](https://github.com/pynickle/Better-Client/commit/76fec1debf15ba9074b8694e6a6d93c8fcdc04f1))

## [7.11.0](https://github.com/pynickle/Better-Client/compare/v7.10.1...v7.11.0) (2025-12-05)

### ✨ Features

* add totem bar ([8285fa3](https://github.com/pynickle/Better-Client/commit/8285fa3d32503b8aef9d672fe32e3aaec5b8e8f9))

## [7.10.1](https://github.com/pynickle/Better-Client/compare/v7.10.0...v7.10.1) (2025-12-04)

### 🐛 Bug Fixes

* fix crash on 7.10.0 ([f243ed1](https://github.com/pynickle/Better-Client/commit/f243ed123a64a7d51c4349b0630031cdd8aac15e))

## [7.10.0](https://github.com/pynickle/Better-Client/compare/v7.9.1...v7.10.0) (2025-12-03)

### ✨ Features

* add lower shield ([3db2f88](https://github.com/pynickle/Better-Client/commit/3db2f88cf0ae68d733b941a89e8b4fa70455009a))

## [7.9.1](https://github.com/pynickle/Better-Client/compare/v7.9.0...v7.9.1) (2025-11-28)

### 🚀 Improvements

* improve trading hud pos choice ([a70c715](https://github.com/pynickle/Better-Client/commit/a70c71596c25f9a8c369a5b82e1c3ca5ca17eaec))

## [7.9.0](https://github.com/pynickle/Better-Client/compare/v7.8.0...v7.9.0) (2025-11-27)

### ✨ Features

* add faster climbing support for scaffolding ([8c1f6f1](https://github.com/pynickle/Better-Client/commit/8c1f6f1f3b6c72e18eb0c3725db3292c6e0ea732))

## [7.8.0](https://github.com/pynickle/Better-Client/compare/v7.7.2...v7.8.0) (2025-11-25)

### ✨ Features

* add hover action for timestamp before chat messages ([d462780](https://github.com/pynickle/Better-Client/commit/d462780eabeb634120c740a5674566c1f82c2d01))

### 🐛 Bug Fixes

* fix neoforge can not start ([5992121](https://github.com/pynickle/Better-Client/commit/5992121e7eedf1dbb7eb6916f866f8de15c53364))

### 🚀 Improvements

* use enum dropdown controller instead of enum controller ([7109022](https://github.com/pynickle/Better-Client/commit/71090226b673f4d27d82c9e5a3fc6dc77867e1b3))

## [7.7.2](https://github.com/pynickle/Better-Client/compare/v7.7.1...v7.7.2) (2025-11-24)

### 🐛 Bug Fixes

* fix missing formatter ([c413900](https://github.com/pynickle/Better-Client/commit/c413900251d572610ef74565f8acfd8af4220f8d))

### 🔧 Miscellaneous Changes

* update dependency ([502978a](https://github.com/pynickle/Better-Client/commit/502978a918957fcafed2e327d00749aec8837549))
* update dependency ([eb6f34f](https://github.com/pynickle/Better-Client/commit/eb6f34f0e133144609451bdc113d25d0d8ced813))
* update dependency ([361c31f](https://github.com/pynickle/Better-Client/commit/361c31ff356f8dcfefc31f69a7680f37a0f25360))
* update dependency ([3831920](https://github.com/pynickle/Better-Client/commit/38319201128ab649606c9dc6d39d59fbe51ad568))

### 🚀 Improvements

* add common trading hud pos ([eee84ba](https://github.com/pynickle/Better-Client/commit/eee84ba566af11911d19fb5bf7488c60f6c09875))

## [7.7.1](https://github.com/pynickle/Better-Client/compare/v7.7.0...v7.7.1) (2025-11-17)

### 🚀 Improvements

* use tick box for boolean options in config ([e0a6821](https://github.com/pynickle/Better-Client/commit/e0a682111c84dab1c37691b0a4a2cb12dfbfce01))

## [7.7.0](https://github.com/pynickle/Better-Client/compare/v7.6.1...v7.7.0) (2025-11-15)

### ✨ Features

* add invisible item frame ([3abd806](https://github.com/pynickle/Better-Client/commit/3abd806b56e4518d3675555709586363795e1140))

## [7.6.1](https://github.com/pynickle/Better-Client/compare/v7.6.0...v7.6.1) (2025-11-11)

### 🐛 Bug Fixes

* fix incorrect lang key ([6803cab](https://github.com/pynickle/Better-Client/commit/6803caba7d1ee5b0dc5aca29c168017dd1f3ffb6))

## [7.6.0](https://github.com/pynickle/Better-Client/compare/v7.5.0...v7.6.0) (2025-11-11)

### ✨ Features

* add trial spawner timer ([12e916f](https://github.com/pynickle/Better-Client/commit/12e916fa3b00b51f51063255efcd7ddc71bbffd9))
* allow editing of the alpha value for timer text color ([2ec2c68](https://github.com/pynickle/Better-Client/commit/2ec2c68657e6e00507fd26092834696d43c7893a))

### 🐛 Bug Fixes

* fix biome title color not working ([8c77a4c](https://github.com/pynickle/Better-Client/commit/8c77a4ca39363b6ed4240cb96f7646059063272f))

### 🔧 Miscellaneous Changes

* change npm to pnpm ([6358d23](https://github.com/pynickle/Better-Client/commit/6358d233b680d0ab9c2d03053e00f0d7b2b7af91))

## [7.5.0](https://github.com/pynickle/Better-Client/compare/v7.4.3...v7.5.0) (2025-11-06)

### ✨ Features

* add world play time ([6c3c0c2](https://github.com/pynickle/Better-Client/commit/6c3c0c2249497f5db2203cc827859861daeda43d))

## [7.4.3](https://github.com/pynickle/Better-Client/compare/v7.4.2...v7.4.3) (2025-11-04)

### 🐛 Bug Fixes

* fix wrong keymapping category name ([370f044](https://github.com/pynickle/Better-Client/commit/370f0442e156079122bd129f092c1b48eae4063b))

## [7.4.2](https://github.com/pynickle/Better-Client/compare/v7.4.1...v7.4.2) (2025-11-04)

### 🐛 Bug Fixes

* fix suspicious stew tooltip not working ([de29635](https://github.com/pynickle/Better-Client/commit/de296354b900c9babf6c38ac957c9af8ade5fda8))

## [7.4.1](https://github.com/pynickle/Better-Client/compare/v7.4.0...v7.4.1) (2025-11-03)

### 🚀 Improvements

* change the mod icon ([664e15d](https://github.com/pynickle/Better-Client/commit/664e15dadaead39291435daef5c0e1f6536b7dda))
* improve some description ([73e7c7d](https://github.com/pynickle/Better-Client/commit/73e7c7d5b372c728990bc998e6fb8911ec5555a6))

## [7.4.0](https://github.com/pynickle/Better-Client/compare/v7.3.0...v7.4.0) (2025-11-01)

### ✨ Features

* add x and y offset for trading hud ([7a9e9b6](https://github.com/pynickle/Better-Client/commit/7a9e9b6231a5bd908c22c38f5f6867592eb40b15))

## [7.3.0](https://github.com/pynickle/Better-Client/compare/v7.2.4...v7.3.0) (2025-10-31)

### ✨ Features

* add chat formatter ([0c2264f](https://github.com/pynickle/Better-Client/commit/0c2264f9b82543d89a3c73c55ae445c7372da48a))

## [7.2.4](https://github.com/pynickle/Better-Client/compare/v7.2.3...v7.2.4) (2025-10-30)

### 🐛 Bug Fixes

* fix crash when disable fast trading ([225cc34](https://github.com/pynickle/Better-Client/commit/225cc344dd7081fe8fd22296e130f02f246d5443))

## [7.2.3](https://github.com/pynickle/Better-Client/compare/v7.2.2...v7.2.3) (2025-10-26)

### 🐛 Bug Fixes

* make compatible with peek mod ([ed0555a](https://github.com/pynickle/Better-Client/commit/ed0555a45e67462cfe9d2e3b7ce79463d16a0861))

## [7.2.2](https://github.com/pynickle/Better-Client/compare/v7.2.1...v7.2.2) (2025-10-22)

### 🔧 Miscellaneous Changes

* improve release workflow ([d93e3c0](https://github.com/pynickle/Better-Client/commit/d93e3c04dc43b3e1b1915b7d08067d586a150620))
* **release:** 7.2.2 [skip ci] ([ee741c9](https://github.com/pynickle/Better-Client/commit/ee741c9c1648c516f007d8542863df7e90e29036))
* update package ([01d6065](https://github.com/pynickle/Better-Client/commit/01d6065d8164f686a769290e70898f6e93741821))

### 🚀 Improvements

* improve chinese translation ([83d59c9](https://github.com/pynickle/Better-Client/commit/83d59c909bd4b51ed5d3ed69c5f394bfb5cd8766))

## [7.2.2](https://github.com/pynickle/Better-Client/compare/v7.2.1...v7.2.2) (2025-10-22)

### 🔧 Miscellaneous Changes

* improve release workflow ([d93e3c0](https://github.com/pynickle/Better-Client/commit/d93e3c04dc43b3e1b1915b7d08067d586a150620))

### 🚀 Improvements

* improve chinese translation ([83d59c9](https://github.com/pynickle/Better-Client/commit/83d59c909bd4b51ed5d3ed69c5f394bfb5cd8766))

## [7.2.1](https://github.com/pynickle/Better-Client/compare/v7.2.0...v7.2.1) (2025-10-21)

### 🔧 Miscellaneous Changes

* add imp to conventional commits type ([16b6a79](https://github.com/pynickle/Better-Client/commit/16b6a7949e43b06f0ff87613024131597d5cc4b7))
* change language to english for changelog ([8fc4cc8](https://github.com/pynickle/Better-Client/commit/8fc4cc89b9958d11d5935f077fcb86d39e0d2cac))
* **release:** 7.2.1 [skip ci] ([232b4af](https://github.com/pynickle/Better-Client/commit/232b4af11b7dd77a3e3e36506dbfb149a4475a49))
* update package ([2e3bb4c](https://github.com/pynickle/Better-Client/commit/2e3bb4c4806a9953f62e958512783dfd39bcd83c))
* update release rules to make imp trigger a patch ([2f81e8b](https://github.com/pynickle/Better-Client/commit/2f81e8ba8f7846817c37bced88219cfc70a06771))
* update semantic-release-minecraft to test ([168ccb8](https://github.com/pynickle/Better-Client/commit/168ccb82ae7ad2369d20a9bebe8701c7774593b8))

### 🚀 Improvements

* improve the en_us translation for config ([e77d7e1](https://github.com/pynickle/Better-Client/commit/e77d7e1d6732edaf29d1611a6017684ce8e150e0))

## [7.2.1](https://github.com/pynickle/Better-Client/compare/v7.2.0...v7.2.1) (2025-10-21)

### 🔧 Miscellaneous Changes

* add imp to conventional commits type ([16b6a79](https://github.com/pynickle/Better-Client/commit/16b6a7949e43b06f0ff87613024131597d5cc4b7))
* change language to english for changelog ([8fc4cc8](https://github.com/pynickle/Better-Client/commit/8fc4cc89b9958d11d5935f077fcb86d39e0d2cac))
* update release rules to make imp trigger a patch ([2f81e8b](https://github.com/pynickle/Better-Client/commit/2f81e8ba8f7846817c37bced88219cfc70a06771))
* update semantic-release-minecraft to test ([168ccb8](https://github.com/pynickle/Better-Client/commit/168ccb82ae7ad2369d20a9bebe8701c7774593b8))

### 🚀 Improvements

* improve the en_us translation for config ([e77d7e1](https://github.com/pynickle/Better-Client/commit/e77d7e1d6732edaf29d1611a6017684ce8e150e0))

## [7.2.0](https://github.com/pynickle/Better-Client/compare/v7.1.0...v7.2.0) (2025-10-21)

### ✨ 功能更新

* Add suspicious stew effect tooltip ([ea9294a](https://github.com/pynickle/Better-Client/commit/ea9294ab1e89f3e25af9531e358c3366acfa9294))

## [7.1.4](https://github.com/pynickle/Better-Client/compare/v7.1.3...v7.1.4) (2025-10-20)

### 🐛 Bug修复

* update package ([a854522](https://github.com/pynickle/Better-Client/commit/a85452227ccf44dbed0a4196b61786b82ba43887))

## [7.1.3](https://github.com/pynickle/Better-Client/compare/v7.1.2...v7.1.3) (2025-10-20)

### 🐛 Bug修复

* update package ([e3e7617](https://github.com/pynickle/Better-Client/commit/e3e761793409b27e6bc1a113e0cf19122975f0d6))

## [7.1.2](https://github.com/pynickle/Better-Client/compare/v7.1.1...v7.1.2) (2025-10-20)

### 🐛 Bug修复

* update package ([115fd89](https://github.com/pynickle/Better-Client/commit/115fd89ccad08154b3844de2c6253f85735f3bb9))

## [7.1.1](https://github.com/pynickle/Better-Client/compare/v7.1.0...v7.1.1) (2025-10-20)

### 🐛 Bug修复

* update package ([ca659dd](https://github.com/pynickle/Better-Client/commit/ca659dd8d206bda0f003e81324028f6e74725ab8))

## [7.1.2](https://github.com/pynickle/Better-Client/compare/v7.1.1...v7.1.2) (2025-10-20)

### 🐛 Bug修复

* update package ([e262862](https://github.com/pynickle/Better-Client/commit/e262862fdd255fa81d5f594900c01ab9e83dc761))

## [7.1.1](https://github.com/pynickle/Better-Client/compare/v7.1.0...v7.1.1) (2025-10-20)

### 🐛 Bug修复

* update package ([5640d7f](https://github.com/pynickle/Better-Client/commit/5640d7fa09d45c1dbeb808dd9a9c3fac67de2dad))

## 1.0.0 (2025-10-20)

### ✨ 功能更新

* add compass tooltip ([1ffd60d](https://github.com/pynickle/Better-Client/commit/1ffd60ddd497d07bbb025d136dd0b2dc6ff5a407))
* fix glob and use feat to trigger release ([8b3e72c](https://github.com/pynickle/Better-Client/commit/8b3e72c5e481485214144064ea3b5010135bec54))
* port to 1.21.9 ([bf866e9](https://github.com/pynickle/Better-Client/commit/bf866e98759a4bc888ee9b346db6c70c4fb47542))
* remove semantic release git and update minecraft (chore test) ([9ae99e2](https://github.com/pynickle/Better-Client/commit/9ae99e21d8b5b3f085dd6aa21ece3c631eb14310))
* trigger release for test ([810f13f](https://github.com/pynickle/Better-Client/commit/810f13fef1aa56e7b3593f4c6cfda7965331394f))
* Update to semantic-release-minecraft 2.0.0 and change github action ([89c149a](https://github.com/pynickle/Better-Client/commit/89c149a74dcc278ddb4d7358f9fdb106f99514df))
* update version (chore test) ([0182d1a](https://github.com/pynickle/Better-Client/commit/0182d1aee600af89ee133dbba3926a06bd859cdf))

### 🐛 Bug修复

* fix accessWidener Error ([227eb53](https://github.com/pynickle/Better-Client/commit/227eb536cdc6829ae8f81ece700b86cc4a7d19c2))
* fix world icon update config not function ([512aed5](https://github.com/pynickle/Better-Client/commit/512aed5360a8c0cffa61979c11a236dba9695b4d))
* update to 2.0.3 to fix error ([baff0e8](https://github.com/pynickle/Better-Client/commit/baff0e8d20178eb04deacc8b66c7fb1d1d8a5d9e))
* update version to fix error ([b659e70](https://github.com/pynickle/Better-Client/commit/b659e70ce19d8cd3fc465000c39601d4426d5196))
* update version to fix import error again ([c3dab8d](https://github.com/pynickle/Better-Client/commit/c3dab8d027daaabc1e96828debf7b2f9ea12668f))

### 🔧 其他更改

* add publish for master branch ([53eb32d](https://github.com/pynickle/Better-Client/commit/53eb32d4a8ee66e50e2a36981fe31b6c7326218e))
* fix release workflow of game version ([84a2dcb](https://github.com/pynickle/Better-Client/commit/84a2dcbf2c7a6feb6e17c0e8d43adb49adcb4997))
* **release:** 1.0.0 [skip ci] ([be5f55d](https://github.com/pynickle/Better-Client/commit/be5f55dab03c3c40fff9061f951d1633e8cb2c08))
* **release:** 1.0.0 [skip ci] ([052001b](https://github.com/pynickle/Better-Client/commit/052001bbef075d84c5836e02ca8759032ab60180))
* **release:** 7.2.0 [skip ci] ([2845e3a](https://github.com/pynickle/Better-Client/commit/2845e3aa7d78486673c4051b17d7b4ee7d230420))
* **release:** 7.2.0 [skip ci] ([fe6017c](https://github.com/pynickle/Better-Client/commit/fe6017cca735e6fb85d11eff47d88481fb9b0104))
* **release:** 7.2.0 [skip ci] ([ef7f2ec](https://github.com/pynickle/Better-Client/commit/ef7f2ec30b4ce85877fdb6b4427ea4fdc6c12583))
* update version and add glob env ([fd57c15](https://github.com/pynickle/Better-Client/commit/fd57c15d394f0f05fa3d785ebdfa283e22a0c3fa))

## 1.0.0 (2025-10-20)

### ✨ 功能更新

* add compass tooltip ([1ffd60d](https://github.com/pynickle/Better-Client/commit/1ffd60ddd497d07bbb025d136dd0b2dc6ff5a407))
* fix glob and use feat to trigger release ([8b3e72c](https://github.com/pynickle/Better-Client/commit/8b3e72c5e481485214144064ea3b5010135bec54))
* port to 1.21.9 ([bf866e9](https://github.com/pynickle/Better-Client/commit/bf866e98759a4bc888ee9b346db6c70c4fb47542))
* remove semantic release git and update minecraft (chore test) ([9ae99e2](https://github.com/pynickle/Better-Client/commit/9ae99e21d8b5b3f085dd6aa21ece3c631eb14310))
* trigger release for test ([810f13f](https://github.com/pynickle/Better-Client/commit/810f13fef1aa56e7b3593f4c6cfda7965331394f))
* Update to semantic-release-minecraft 2.0.0 and change github action ([89c149a](https://github.com/pynickle/Better-Client/commit/89c149a74dcc278ddb4d7358f9fdb106f99514df))
* update version (chore test) ([0182d1a](https://github.com/pynickle/Better-Client/commit/0182d1aee600af89ee133dbba3926a06bd859cdf))

### 🐛 Bug修复

* fix accessWidener Error ([227eb53](https://github.com/pynickle/Better-Client/commit/227eb536cdc6829ae8f81ece700b86cc4a7d19c2))
* fix world icon update config not function ([512aed5](https://github.com/pynickle/Better-Client/commit/512aed5360a8c0cffa61979c11a236dba9695b4d))
* update version to fix error ([b659e70](https://github.com/pynickle/Better-Client/commit/b659e70ce19d8cd3fc465000c39601d4426d5196))
* update version to fix import error again ([c3dab8d](https://github.com/pynickle/Better-Client/commit/c3dab8d027daaabc1e96828debf7b2f9ea12668f))

### 🔧 其他更改

* add publish for master branch ([53eb32d](https://github.com/pynickle/Better-Client/commit/53eb32d4a8ee66e50e2a36981fe31b6c7326218e))
* fix release workflow of game version ([84a2dcb](https://github.com/pynickle/Better-Client/commit/84a2dcbf2c7a6feb6e17c0e8d43adb49adcb4997))
* **release:** 1.0.0 [skip ci] ([052001b](https://github.com/pynickle/Better-Client/commit/052001bbef075d84c5836e02ca8759032ab60180))
* **release:** 7.2.0 [skip ci] ([2845e3a](https://github.com/pynickle/Better-Client/commit/2845e3aa7d78486673c4051b17d7b4ee7d230420))
* **release:** 7.2.0 [skip ci] ([fe6017c](https://github.com/pynickle/Better-Client/commit/fe6017cca735e6fb85d11eff47d88481fb9b0104))
* **release:** 7.2.0 [skip ci] ([ef7f2ec](https://github.com/pynickle/Better-Client/commit/ef7f2ec30b4ce85877fdb6b4427ea4fdc6c12583))
* update version and add glob env ([fd57c15](https://github.com/pynickle/Better-Client/commit/fd57c15d394f0f05fa3d785ebdfa283e22a0c3fa))

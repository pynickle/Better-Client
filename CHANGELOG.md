## [12.2.2](https://github.com/pynickle/Better-Client/compare/v12.2.1...v12.2.2) (2026-12-31)

### 🐛 Bug Fixes

* **trading-hud:** gate non-vanilla merchants and unsafe held items ([f09182d](https://github.com/pynickle/Better-Client/commit/f09182d71053cde513d1f7b9af23667591013b42))

### ⚡ Performance Improvements

* **bundle-panel:** eliminate per-frame keyboard polling, effect re-sizing, and deep slot checks ([7f70edc](https://github.com/pynickle/Better-Client/commit/7f70edcd77f83136c1a6e2aa37caa5faa6f7d817)), references [#26](https://github.com/pynickle/Better-Client/issues/26)

### 🔧 Miscellaneous Changes

* **build:** bump Minecraft to 26.4.1 and dependencies ([64b43b7](https://github.com/pynickle/Better-Client/commit/64b43b7e2a002c4d154214c8b5ebdb1c0faa7df9))

## [12.2.1](https://github.com/pynickle/Better-Client/compare/v12.2.0...v12.2.1) (2026-12-24)

### ⚡ Performance Improvements

* **chat:** bulk-clear stacked wrapped lines with early exit ([ffa56e7](https://github.com/pynickle/Better-Client/commit/ffa56e7b6ce9898c1c4ecd87fc4a599220ccf264)), references [#29](https://github.com/pynickle/Better-Client/issues/29)
* **potion-bar:** cache visible entries and avoid per-frame allocations ([e717e67](https://github.com/pynickle/Better-Client/commit/e717e6781a490f6390ac3e99d4737c71285acafa)), references [#25](https://github.com/pynickle/Better-Client/issues/25)
* **trading-hud:** cache trading HUD layout and avoid duplicate caption measurement ([a96ab11](https://github.com/pynickle/Better-Client/commit/a96ab11a2ec6b82065010af23ac05f8f4eec2f91)), references [#24](https://github.com/pynickle/Better-Client/issues/24)
* **world:** stream world play-time extraction from statistics JSON ([c79c9d4](https://github.com/pynickle/Better-Client/commit/c79c9d484f8ed76aa8f58b53ec1f6eb19fc89b96)), references [#27](https://github.com/pynickle/Better-Client/issues/27)

### 👷 CI/CD

* **release:** include Minecraft 26.4.1 in published game versions ([2b61e98](https://github.com/pynickle/Better-Client/commit/2b61e9881945b1bedd8813986ab3cb5007e6f303))

## [12.2.0](https://github.com/pynickle/Better-Client/compare/v12.1.5...v12.2.0) (2026-12-23)

### ✨ Features

* **chat:** add non-destructive message stacking ([e40330d](https://github.com/pynickle/Better-Client/commit/e40330d12da11f4746a1f6b7e33cac141d26f06b))

### 🐛 Bug Fixes

* **chat:** address code review findings on message stacking ([71ab6c5](https://github.com/pynickle/Better-Client/commit/71ab6c5c0e6ceebd3b13dbe8b86d5d9899ccf3a3))

### 👷 CI/CD

* harden release plugin order, gradle build, concurrency, and permissions ([27bd751](https://github.com/pynickle/Better-Client/commit/27bd7511e39d402562a17006b6e259303e397b17))

### 🔧 Miscellaneous Changes

* clean up unused entries in .gitignore ([3c02832](https://github.com/pynickle/Better-Client/commit/3c02832da2f1a51e4aa784071bbb1d233842976d))
* **deps:** bump semantic-release plugins and tooling ([04a91cb](https://github.com/pynickle/Better-Client/commit/04a91cb8d86475ac9499649536af750e52bca76f))

## [12.1.5](https://github.com/pynickle/Better-Client/compare/v12.1.4...v12.1.5) (2026-12-16)

### 🐛 Bug Fixes

* **neoforge:** fix 26.4 client startup and world join crashes ([1f5441c](https://github.com/pynickle/Better-Client/commit/1f5441cd1b4b1578b3a33804cc6d3d2c3a0c26cf)), closes [Component#visitUnbounded](https://github.com/pynickle/Component/issues/visitUnbounded) [GatherDataEvent#addProvider](https://github.com/pynickle/GatherDataEvent/issues/addProvider)

## [12.1.4](https://github.com/pynickle/Better-Client/compare/v12.1.3...v12.1.4) (2026-12-13)

### 🐛 Bug Fixes

* **bundle-panel:** hide groups without matching items during search ([3c43170](https://github.com/pynickle/Better-Client/commit/3c431702a5df5ca57423dcd247b83c532f24fdc8))

## [12.1.3](https://github.com/pynickle/Better-Client/compare/v12.1.2...v12.1.3) (2026-12-12)

### 🐛 Bug Fixes

* **chat:** prevent mention color from leaking into trailing text ([7f2bd54](https://github.com/pynickle/Better-Client/commit/7f2bd549d1062c96e9319257122928a6a03913b6))

## [12.1.2](https://github.com/pynickle/Better-Client/compare/v12.1.1...v12.1.2) (2026-12-12)

### 🐛 Bug Fixes

* **chat:** enable mention autocomplete for published LAN hosts ([e224f05](https://github.com/pynickle/Better-Client/commit/e224f0599469e5dac1ba9941c630a2a63ff8fc6f))

## [12.1.1](https://github.com/pynickle/Better-Client/compare/v12.1.0...v12.1.1) (2026-12-12)

### 🐛 Bug Fixes

* **biome-title:** follow the world's cave biome tag ([2cc071f](https://github.com/pynickle/Better-Client/commit/2cc071f924f661ae5c41541c545bedd4c46b63e0))
* **biome-title:** show surface titles while walking ([f5a2af5](https://github.com/pynickle/Better-Client/commit/f5a2af59ab3fac00a8596f9366ac69029b28db3c))

## [12.1.0](https://github.com/pynickle/Better-Client/compare/v12.0.1...v12.1.0) (2026-12-12)

### ✨ Features

* **bundle-panel:** add in-panel view toggle, empty slot hover, and snapshot caching ([770e64e](https://github.com/pynickle/Better-Client/commit/770e64e9ada025cf30cfc11cbf25d5e074fff823))

## [12.0.1](https://github.com/pynickle/Better-Client/compare/v12.0.0...v12.0.1) (2026-12-09)

### 🐛 Bug Fixes

* **client:** defer tutorial skip until game load completes ([54b3525](https://github.com/pynickle/Better-Client/commit/54b3525dcd8ced7e8bcf659e6e10b473713bc077)), closes [#20](https://github.com/pynickle/Better-Client/issues/20)

## [12.0.0](https://github.com/pynickle/Better-Client/compare/v11.3.0...v12.0.0) (2026-12-09)

### ⚠ BREAKING CHANGES

* port to 26.4

### ✨ Features

* port to 26.4 ([7692f3e](https://github.com/pynickle/Better-Client/commit/7692f3e02132090793d7e0cbd230879517743e39))

### 🐛 Bug Fixes

* **mixin:** fix 26.4 screen init hooks and slot invokers ([85ad75a](https://github.com/pynickle/Better-Client/commit/85ad75af56d09b6790231ffe6eeae8f8d94fd77d))

## [11.3.0](https://github.com/pynickle/Better-Client/compare/v11.2.2...v11.3.0) (2026-12-09)

### ✨ Features

* **screen:** hide ambient status effect HUD icons and particles ([001ab08](https://github.com/pynickle/Better-Client/commit/001ab08ff7fa35100896716e72c2d3f194db1149))

### 📚 Documentation

* add multi-version maintenance guide and update README ([52ffc22](https://github.com/pynickle/Better-Client/commit/52ffc22ed4f2986d30cf2ec204b5debe3fd9ee18))

### 📦 Build System

* **gradle:** upgrade Gradle wrapper to 9.9.3 ([369be1a](https://github.com/pynickle/Better-Client/commit/369be1a56abda40470c9782096ecdbaf3aa50e57))

## [11.2.2](https://github.com/pynickle/Better-Client/compare/v11.2.1...v11.2.2) (2026-12-06)

### 🐛 Bug Fixes

* **book:** replace static edit tracking with page diffing and unify book scroll ([032feda](https://github.com/pynickle/Better-Client/commit/032feda1e51163c21bbb8d9380dcdf46a73cd244))
* **config:** harden config normalization, dynamic lower shield, and config screen UX ([9a2622c](https://github.com/pynickle/Better-Client/commit/9a2622ced91fcc228404b79bfff69e49f7c28b50))
* **gameplay:** scope client weather to client levels and fix night vision, totem bar, and trial spawner ([eb2b71f](https://github.com/pynickle/Better-Client/commit/eb2b71f6d77f6a48f9adfcb6a388a4fa9494d993))
* **lang:** polish localization descriptions and remove orphaned keys ([212839f](https://github.com/pynickle/Better-Client/commit/212839fe660eb3635ff111e7bc068de66f817d43))
* **merchant:** fix fast trading clicks, bounds checks, alt-tooltip cache, and trading HUD polish ([676c18a](https://github.com/pynickle/Better-Client/commit/676c18a48abb2e2f7537b9206e696a669c366a65))
* **rendering:** restore ARGB alpha for ping display, world play time, and biome title ([a18c9aa](https://github.com/pynickle/Better-Client/commit/a18c9aac537c06b51bcdfd05bae283ab4af9e4de))
* **tooltip:** fix durability placeholders, compass lodestone fallback, and bar allocation ([b35ef13](https://github.com/pynickle/Better-Client/commit/b35ef13b18de66c14ef2fcc379b899a0c41630f1))
* **world:** isolate dimension keys and clean up world-scoped state on disconnect ([cc7a6f3](https://github.com/pynickle/Better-Client/commit/cc7a6f31b1ec8c38ce179df05fd677316ad22438))

### 📚 Documentation

* polish README with configuration, build, and test instructions ([1f28cbc](https://github.com/pynickle/Better-Client/commit/1f28cbc5724e1bd0534b66e614198f7ed59cf4ba))

### ⚡ Performance Improvements

* **chat:** cache history boundary layout, precompile chat formatters, and optimize hot paths ([4d91d0d](https://github.com/pynickle/Better-Client/commit/4d91d0d18f584dc8f6d178564bf0896fa7babf15))
* **hud:** optimize bundle panel snapshots, potion bar, trial spawner renderer, and hot paths ([f613f89](https://github.com/pynickle/Better-Client/commit/f613f8963d43571293b23995ac3e222261137417))

### ✅ Tests

* **common:** add unit tests for book scroll, config normalization, utils, and lang parity ([f8409f2](https://github.com/pynickle/Better-Client/commit/f8409f267fae986969407d7b4df7acd4d0bd824a))

### 👷 CI/CD

* **release:** pass CURSEFORGE_API_KEY to semantic-release ([9baaa15](https://github.com/pynickle/Better-Client/commit/9baaa15d5e6f7184400d5ebf3e3b9b4a34723c71))
* **release:** set up Node.js LTS for semantic-release and run tests ([ec97496](https://github.com/pynickle/Better-Client/commit/ec97496725fd904fcf78dbf06462224eb91a042c))

### 🔧 Miscellaneous Changes

* **build:** bump NeoForge to 26.3.0.119 ([cea1e80](https://github.com/pynickle/Better-Client/commit/cea1e80192f8ee63118a612b14360cfeae8ec513))
* **deps:** bump semantic-release dependencies ([804a498](https://github.com/pynickle/Better-Client/commit/804a4987105698072123865d91b9e96b46fe1004))

## [11.2.1](https://github.com/pynickle/Better-Client/compare/v11.2.0...v11.2.1) (2026-11-29)

### 🐛 Bug Fixes

* **biome-title:** release the visit save latch after a write failure ([8b3194c](https://github.com/pynickle/Better-Client/commit/8b3194cff80631180032cecf7b5add9de4e8d4af))
* **config:** keep a failed client.json load and open screens apart ([828e7ce](https://github.com/pynickle/Better-Client/commit/828e7cea7c8ce47d6decfd82bfb6df37837a7527))
* **metadata:** declare the mod client-only on Java 25 ([b2ea0f6](https://github.com/pynickle/Better-Client/commit/b2ea0f69bffa9b2a82063ece1e0154eddd230e9f))

## [11.2.0](https://github.com/pynickle/Better-Client/compare/v11.1.0...v11.2.0) (2026-11-28)

### ✨ Features

* **bundle-panel:** align panel layout and speed up split transfers ([4a0596e](https://github.com/pynickle/Better-Client/commit/4a0596e4ca4a617ce5c97391101a1794364720ed))

### 🐛 Bug Fixes

* **bundle-panel:** delay busy indicator and wrap status bar with ellipsis ([d4f0000](https://github.com/pynickle/Better-Client/commit/d4f000080b3dce184c7f4eb8663c4da0770a561d))
* **trading-hud:** keep player merchant screens open ([1a8f37e](https://github.com/pynickle/Better-Client/commit/1a8f37e8a4c67792535ec42f8f8694261c97237c))

### 🔧 Miscellaneous Changes

* **build:** bump Fabric, NeoForge, ModMenu, and Gradle ([c970ad8](https://github.com/pynickle/Better-Client/commit/c970ad8f59458d9c26ade4675f712ce0fa4a8e1a))

## [11.1.0](https://github.com/pynickle/Better-Client/compare/v11.0.2...v11.1.0) (2026-10-14)

### ✨ Features

* **bundle-panel:** add vanilla-styled bundle inventory panel ([ad7e7d9](https://github.com/pynickle/Better-Client/commit/ad7e7d99244ad25281194de0044307f3a34302ed)), closes [#18](https://github.com/pynickle/Better-Client/issues/18) [#18](https://github.com/pynickle/Better-Client/issues/18)

### 🐛 Bug Fixes

* **bundle-panel:** align panel elements to one shared padding ([4a8413d](https://github.com/pynickle/Better-Client/commit/4a8413dc82d4e72b063b538db97cfc47b259c6da))
* **bundle-panel:** pin count labels to one bottom-right corner ([ea21581](https://github.com/pynickle/Better-Client/commit/ea21581834b3d11e2ac322939b91b9874abed72e))
* **bundle-panel:** place button labels where vanilla places them ([e474b17](https://github.com/pynickle/Better-Client/commit/e474b1751e1ffe8b30b0fd9c3f92deacc30b8d3e))
* **bundle-panel:** restore native input and live inventory updates ([5638f69](https://github.com/pynickle/Better-Client/commit/5638f69bf0b62f16ef4a61ddeacb0b467884d3eb))
* **bundle-panel:** stop exhausting the sound pool on transfers ([8f3cdbc](https://github.com/pynickle/Better-Client/commit/8f3cdbcfcf29544da433f1f220acdea5a4b7634f)), closes [ClientLevel#playSeededSound](https://github.com/pynickle/ClientLevel/issues/playSeededSound)
* **sound:** suppress synthetic bundle click sounds in both loaders ([8c7ca86](https://github.com/pynickle/Better-Client/commit/8c7ca8665f496f890219d663273bd21d90038715)), closes [LocalPlayer#playSound](https://github.com/pynickle/LocalPlayer/issues/playSound) [ClientLevel#playLocalSound](https://github.com/pynickle/ClientLevel/issues/playLocalSound) [QuietClicks#run](https://github.com/pynickle/QuietClicks/issues/run)

### 📚 Documentation

* define the bundle panel in the glossary ([8f748eb](https://github.com/pynickle/Better-Client/commit/8f748eb1ee1e18e1d9ba4f3be3abe598a85d15dc))

### 🔧 Miscellaneous Changes

* ignore the .dsh tooling directory ([fe62039](https://github.com/pynickle/Better-Client/commit/fe62039ebddf9aab3d25279a7b4d2fe10fa3d23f))

## [11.0.2](https://github.com/pynickle/Better-Client/compare/v11.0.1...v11.0.2) (2026-10-13)

### 🐛 Bug Fixes

* **trading-hud:** keep enchantment captions on screen ([14346ba](https://github.com/pynickle/Better-Client/commit/14346ba62d50fa8f6d8484543d9b803703ef9505))

## [11.0.1](https://github.com/pynickle/Better-Client/compare/v11.0.0...v11.0.1) (2026-10-12)

### 🐛 Bug Fixes

* **bundle-up:** fill the hovered bundle from the Main inventory ([e8b8a22](https://github.com/pynickle/Better-Client/commit/e8b8a225c46a4d2e225dd010fc456fd09a89b296)), closes [#17](https://github.com/pynickle/Better-Client/issues/17)

### 📚 Documentation

* **bundle-up:** record the Main inventory terms and decision ([c9a1c7e](https://github.com/pynickle/Better-Client/commit/c9a1c7ee8ee2d068191fb4cbd06133df8fb4ee8d))

## [11.0.0](https://github.com/pynickle/Better-Client/compare/v10.7.0...v11.0.0) (2026-10-11)

### ⚠ BREAKING CHANGES

* port to 26.3

### ✨ Features

* **chat:** draw the history boundary above the restored span ([87405a4](https://github.com/pynickle/Better-Client/commit/87405a4a67146018cb9aa283068ebdda6c018ade)), closes [#16](https://github.com/pynickle/Better-Client/issues/16)
* port to 26.3 ([08fe161](https://github.com/pynickle/Better-Client/commit/08fe161e9e03244d867bd7740d96e1515407b971))

### 🐛 Bug Fixes

* **chat:** cap the number of stored chat sessions ([d5435cd](https://github.com/pynickle/Better-Client/commit/d5435cd772a86a39aadc206470fe9bbec986dc18))
* **chat:** cast delayed deletions through the mixin accessor ([61f0e5c](https://github.com/pynickle/Better-Client/commit/61f0e5c82fd1cd41b7effe39ae778a20d2be9068))
* **chat:** clamp the configured chat history limit ([e81996c](https://github.com/pynickle/Better-Client/commit/e81996c602c921ddff77b1be4db17fe37427b666))
* **chat:** clean restored chat separators on save by default ([d6801e3](https://github.com/pynickle/Better-Client/commit/d6801e32b2332b1e2acd1df4f8e2e31714f521c9))
* **chat:** flush chat history before shutdown ([14dd21d](https://github.com/pynickle/Better-Client/commit/14dd21de57f89ab19aa1f60d33bd5b60aca05bcb))
* **chat:** ignore a malformed chat signature ([3022865](https://github.com/pynickle/Better-Client/commit/3022865b783bc10fb87d3722d02ae4bc20f3d2d1))
* **chat:** keep command suggestions while typing ([d186b18](https://github.com/pynickle/Better-Client/commit/d186b18a12ea22c519b300c5e70d2ee205538ee8))
* **chat:** keep pending chat deletions ([4e2304c](https://github.com/pynickle/Better-Client/commit/4e2304c50b408ba94d0e393ef04bb13a94008d1e))
* **chat:** keep separator colors out of session names ([bba3522](https://github.com/pynickle/Better-Client/commit/bba35229c384b2afa5bb3b1d93df7f85f71f5932))
* **chat:** load chat history off the client thread ([7ffc2ed](https://github.com/pynickle/Better-Client/commit/7ffc2edd9b76306c82511959db6236764f19fe34))
* **chat:** recolor mentions without flattening components ([d7be71c](https://github.com/pynickle/Better-Client/commit/d7be71c5a2af02a6283250019149c16a7f063a51))
* **chat:** save chat history atomically ([3710305](https://github.com/pynickle/Better-Client/commit/37103055fade29901fd70404eec05e8a5890700b))
* decorate player chat without replacing it as a system message ([6d1d964](https://github.com/pynickle/Better-Client/commit/6d1d96451edfdfb1e7d88ca26ecc90bbab81f8dd))

### 📚 Documentation

* add glossary, history-boundary adr, and agent guides ([b9ef1a9](https://github.com/pynickle/Better-Client/commit/b9ef1a9c1e8557e60928786859dced885a0b0aa5))
* drop NeoForge-only note from world icon update option ([d04e96d](https://github.com/pynickle/Better-Client/commit/d04e96dfebd47281f566a81c1ea17d0da8b913ba))

### 📦 Build System

* update gradle wrapper to 9.8.0 ([43abba7](https://github.com/pynickle/Better-Client/commit/43abba7b552e5befaa900b4a1ef092fb8c718bec))

### 🔧 Miscellaneous Changes

* ignore agent tool directories in gitignore ([7c5a027](https://github.com/pynickle/Better-Client/commit/7c5a0275bff304166308ac26244451e433c7e674))
* update fabric api, neoforge and modmenu versions ([181f998](https://github.com/pynickle/Better-Client/commit/181f99855a8fc67667aa69014405d67170203b39))
* use conventionalcommits preset for release commit analyzer ([0417298](https://github.com/pynickle/Better-Client/commit/04172986928d7f0cedd4d4b3b91b41bc04a4145f))

## [10.7.0](https://github.com/pynickle/Better-Client/compare/v10.6.0...v10.7.0) (2026-09-23)

### ⚠ BREAKING CHANGES

* port to 26.3

### ✨ Features

* port to 26.3 ([5bee5e9](https://github.com/pynickle/Better-Client/commit/5bee5e9e39c87f19a9e58b3ca50309d931c15a37))

### 🐛 Bug Fixes

* fix neoforge crashes ([6c7e122](https://github.com/pynickle/Better-Client/commit/6c7e122500dc395c5676e6deaca2c125c88ad428))

### 🔧 Miscellaneous Changes

* update deps ([b52911b](https://github.com/pynickle/Better-Client/commit/b52911b00b615bc18bc957a3dfe05d605826f5e1))

### 🚀 Improvements

* make new item marker default closed ([1c0849a](https://github.com/pynickle/Better-Client/commit/1c0849acc6c60a9acc3fe3c61b17efb2b69e433e))

## [10.6.0](https://github.com/pynickle/Better-Client/compare/v10.5.0...v10.6.0) (2026-08-01)

## [10.5.0](https://github.com/pynickle/Better-Client/compare/v10.4.0...v10.5.0) (2026-07-29)

## [10.4.0](https://github.com/pynickle/Better-Client/compare/v10.3.0...v10.4.0) (2026-07-26)

## [10.3.0](https://github.com/pynickle/Better-Client/compare/v10.2.1...v10.3.0) (2026-07-26)

## [10.2.1](https://github.com/pynickle/Better-Client/compare/v10.2.0...v10.2.1) (2026-07-26)

## [10.2.0](https://github.com/pynickle/Better-Client/compare/v10.1.0...v10.2.0) (2026-06-27)

### ✨ Features

* add new item marker ([325298f](https://github.com/pynickle/Better-Client/commit/325298f0a51d338f903fe80f63d3cabf567b52fc))

## [10.1.0](https://github.com/pynickle/Better-Client/compare/v10.0.0...v10.1.0) (2026-06-24)

### ✨ Features

* add potion bar max effects ([98b4e2b](https://github.com/pynickle/Better-Client/commit/98b4e2be710ed2c436d443e0da078f420b8368bf))

### 🔧 Miscellaneous Changes

* update ci ([ed74893](https://github.com/pynickle/Better-Client/commit/ed74893213d0036e4203948391a624effc758899))
* update gradle & mc related versions ([3f67171](https://github.com/pynickle/Better-Client/commit/3f67171101e795d5d21ed323635ad3e4e9f38f51))

### 🚀 Improvements

* improve mod detection for config ([067fdc8](https://github.com/pynickle/Better-Client/commit/067fdc8a5f525ad85fd5539f694975dcacb95925))

## [10.0.0](https://github.com/pynickle/Better-Client/compare/v9.4.1...v10.0.0) (2026-06-16)

### ⚠ BREAKING CHANGES

* port to 26.2

### ✨ Features

* port to 26.2 ([15d2cdf](https://github.com/pynickle/Better-Client/commit/15d2cdffead7b985d8666e8fcb6a80e8deb45f97))

### 🐛 Bug Fixes

* fix fabric error ([15c4af6](https://github.com/pynickle/Better-Client/commit/15c4af652cd3c0bf5d953b4ab93c76ed513c1e72))

### 🔧 Miscellaneous Changes

* update dependencies ([b5e94a4](https://github.com/pynickle/Better-Client/commit/b5e94a45c54572ab19a09b6b0db81c85be7f7318))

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

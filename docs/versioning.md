# Multi-Version Maintenance Guide

All actively maintained Minecraft versions of **Better Client** live in this repository as dedicated release branches.

## Active Branch Matrix

| Minecraft Version | Branch | Java | Gradle | Loom Plugin | Loaders | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| `26.4` | `master` | Java 25 | `9.9.3` | `loom-no-remap` (`1.17-SNAPSHOT`) | Fabric, NeoForge | Primary development branch |
| `26.1`–`26.1.2` | `mc-26.1.2` | Java 25 | `9.9.3` | `loom-no-remap` (`1.17-SNAPSHOT`) | Fabric, NeoForge | Full feature parity with `master` |
| `1.21.1` | `mc-1.21.1` | Java 21 | `8.14.5` | `loom` (`1.13-SNAPSHOT`, remapped + Parchment) | Fabric, NeoForge | No Bundle Panel (requires 1.21.2+ bundle selection) |

> Versions `1.21.2` through `1.21.11`, `26.2`, and `26.3` are no longer maintained.

## Building & Testing Per Branch

- **`master` (`26.4`) and `mc-26.1.2` (`26.1.2`)** — require **Java 25**:
  ```bash
  ./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava :common:test
  ./gradlew :fabric:build :neoforge:build
  ```
- **`mc-1.21.1` (`1.21.1`)** — requires **Java 21**:
  ```bash
  ./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava :common:test
  ./gradlew :fabric:build :neoforge:build
  ```

## Intentional Version Differences

### `master` (`26.4`) vs `mc-26.1.2` (`26.1.2`)

Full feature parity. Only vanilla API and input-backend deltas differ:

- `net.minecraft.client.gui.Hud` (`26.4`) vs `net.minecraft.client.gui.Gui` (`26.1.2`)
- `minecraft.gui.screen()` / `minecraft.gui.setScreen(...)` (`26.4`) vs `minecraft.screen` / `minecraft.setScreen(...)` (`26.1.2`)
- `minecraft.gui.hud.isHidden()` (`26.4`) vs `minecraft.options.hideGui` (`26.1.2`)
- `GuiPipeline.TEXTURED` and single-argument `extractRenderState(GuiGraphicsExtractor)` / `extractContents(GuiGraphicsExtractor)` (`26.4`) vs `RenderPipelines.GUI_TEXTURED` and `(graphics, mouseX, mouseY, delta)` (`26.1.2`)
- `SlotWidget` / `SlotGroup` & `AbstractContainerScreen#getHoveredSlot()` / `slotClicked(SlotWidget, ...)` (`26.4`) vs `AbstractContainerScreen#hoveredSlot` / `extractSlot` / `slotClicked(Slot, ...)` (`26.1.2`)
- `BuiltInClientRegistries` / `ClientRegistries` (`26.4`) vs `SelectItemModelProperties.ID_MAPPER` / `RegisterSelectItemModelPropertyEvent` (`26.1.2`)
- `ClientSuggestionContext#customTabSuggestions` (`26.4`) vs `ClientSuggestionProvider#getCustomTabSuggestions` (`26.1.2`)
- `MerchantScreen.TradeOfferButton#extractButtonArrows` & `selectedOfferIndex` (`26.4`) vs `MerchantScreen#extractButtonArrows` & `shopItem` (`26.1.2`)
- `PlayerTabOverlay#extractContents` (`26.4`) vs `PlayerTabOverlay#extractRenderState` (`26.1.2`)
- `GameRenderer#nightVisionScale` (`26.4`) vs `GameRenderer#getNightVisionScale` (`26.1.2`)
- `Minecraft#pauseGame` calls `Gui#setPauseScreen` (`26.4`) vs `Minecraft#setScreen` (`26.1.2`)
- `InputConstants.Type.KEYBOARD` & SDL3 (`26.4`) vs `InputConstants.Type.KEYSYM` & GLFW (`26.1.2`)
- `EntityTypes` (`26.4`) vs `EntityType` (`26.1.2`)
- `BundleContents#itemCopies()` / `asMutable()` (`26.4`) vs `itemCopyStream()` / `new BundleContents.Mutable(...)` (`26.1.2`)
- `PoseStack#rotate` (`26.4`) vs `PoseStack#mulPose` (`26.1.2`)
- `neoforge.mods.toml`: `iconFile` (`26.4`) vs `logoFile` (`26.1.2`)

### `mc-1.21.1` (`1.21.1`)

- **Removed high-version-only features:**
  - **Bundle Panel** (`enableBundlePanel`): removed because Minecraft 1.21.1 lacks `ServerboundSelectBundleItemPacket`, `ItemTags.BUNDLES`, and arbitrary in-bundle item selection (introduced in 1.21.2). **Bundle Up** (`enableBundleUp`) remains supported.
- **Adapted implementations:**
  - **Axolotl Bucket Fix**: uses `ItemProperties.register(...)` + `assets/minecraft/models/item/axolotl_bucket.json` overrides and `DataComponents.BUCKET_ENTITY_DATA` instead of 1.21.4+ `SelectItemModelProperty`.
  - **Lower Shield**: implemented directly via `ItemInHandRendererMixin` (no Mixson runtime dependency; updates immediately without resource reload).
  - **Music Pause**: uses `SoundManager#pause()` (1.21.1 predates `SoundSource.UI` and `SoundManager#pauseAllExcept`).
  - **Zero Architectury API runtime dependency**: shares `ClientLifecycleEvents` and loader bootstraps (`BetterClientFabricBootstrap` / `BCClientNeoforge`), with YACL remaining optional.
- **Key 1.21.1 API / build deltas:**
  - `ResourceLocation` (not `Identifier`), `GuiGraphics` (not `GuiGraphicsExtractor`), `ClickType` (not `ContainerInput`), `net.minecraft.Util`, `net.minecraft.client.GuiMessage` / `GuiMessageTag`, `net.minecraft.world.entity.npc.*`, `FastColor.ARGB32` (not `ARGB`).
  - `accessWidener v2 named` in `common` mirrored in `neoforge/src/main/resources/META-INF/accesstransformer.cfg`.
  - Mixin targets: `SuspiciousStewItem#appendHoverText`, `ClientSuggestionProvider#getCustomTabSugggestions` (3 `g`s in 1.21.1), `ChatComponent#render`, `Gui#renderSlot`/`renderEffects`/`renderVehicleHealth`, `TrialSpawnerRenderer#render`, `WorldSelectionList.WorldListEntry#render`, `MultiPlayerGameMode#interactAt`.

## Backport Workflow

1. Implement and test changes on `master` (`26.4`) first.
2. Backport to `mc-26.1.2` and `mc-1.21.1` as needed (skipping Bundle Panel changes on `mc-1.21.1`).
3. Verify on each modified branch:
   - `./gradlew :fabric:build :neoforge:build :common:test`
   - On `mc-1.21.1`, verify `:fabric:remapJar` and `:neoforge:remapJar` produce zero `Cannot remap ...` warnings.
   - Keep Gradle 9 branches pinned to Gradle `9.9.3`.
4. Commit using Conventional Commits (`type(scope): description`).

## Release CI

Each active branch has its own `.github/workflows/release.yml` and `.releaserc.json` scoped to that branch:

- Runs `./gradlew :common:test` before invoking `bunx semantic-release`.
- Uses Bun (`oven-sh/setup-bun@v2`) + Node.js LTS (`actions/setup-node@v7`, required by `semantic-release@26+`).
- Required repository secrets: `CURSEFORGE_API_KEY`, `CURSEFORGE_TOKEN`, `MODRINTH_TOKEN`, plus default `GITHUB_TOKEN`.
- Output JAR globs:
  - `master` & `mc-26.1.2`: `${loader}/build/libs/better_client-${nextRelease.version}.jar`
  - `mc-1.21.1`: `${loader}/build/libs/better_client-${loader}-${nextRelease.version}.jar`

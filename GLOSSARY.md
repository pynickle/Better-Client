# Better Client

Client-side Minecraft mod. These terms name concepts the features share.

## Chat history

**History boundary**:
The point where the current restore separates newly received chat from the chat loaded for that restore. It records when that session disconnected, and it sits above the anchor message.
_Avoid_: Separator, separator line, restored-history separator, marker

**Anchor message**:
The newest real message still in the restored span.

**Restored span**:
The real chat messages loaded by the current restore.
_Avoid_: Restored history, old chat

## Message stacking

**Message stacking**:
Combining repeated chat messages into one entry with a **stack counter** instead of showing each copy separately.
_Avoid_: Folding, collapsing, deduplication, compacting

**Stack counter**:
The badge rendered alongside a stacked message showing how many repeated copies it represents; it is not part of the chat message itself.
_Avoid_: Dupe counter, occurrence suffix, badge text

**Lookback window**:
The bound on how far back **message stacking** searches for a match, limited by both message count and elapsed time since the previous occurrence; it never crosses the **history boundary**.
_Avoid_: Compact distance, search depth, history window

## Bundle up

**Bundle up**:
Filling the bundle under the pointer with items from the main inventory.
_Avoid_: Sort, deposit, loot, quick-store

**Main inventory**:
The player's storage slots, excluding the hotbar and the equipment slots.
_Avoid_: Inventory, backpack

**Equipment slots**:
The armor slots and the offhand slot.
_Avoid_: Armor slots

## Bundle panel

**Bundle panel**:
A companion to the player's inventory that shows the contents of bundles carried in the main inventory, hotbar, or offhand. Nested bundles appear as items without expanding their contents.
_Avoid_: Extra inventory, extra storage

**Grouped view**:
A bundle panel view that presents each bundle's contents in a separate group.

**Merged view**:
A bundle panel view that combines the contents of the included bundles into one list, totaling items that can stack together under vanilla rules. Items with different names, enchantments, durability, or stored contents remain separate.

## Trading HUD

**Trading HUD anchor**:
The screen corner the trading HUD is pinned to.
_Avoid_: Alignment, right alignment, anchor

**Enchantment caption**:
The enchantment names of one offer's result, shown with that offer.
_Avoid_: Enchantment text, label

## Biome title

**Biome visit**:
The biomes already entered in one world, so each biome's title is shown only the first time.
_Avoid_: Visit log, exploration data, biome save

## Ambient effects

**Ambient effect**:
A status effect flagged as ambient by the game, such as effects granted by a beacon or conduit.
_Avoid_: Beacon effect, aura effect

## Auto-adapt

**Auto-adapt**:
A feature's choice of automatic, on, or off. Automatic means the feature yields when a conflicting mod is present.
_Avoid_: Auto detect, compatibility mode

# Stack counter is not part of the chat message

Repeated chat messages need a visible **stack counter**, but mutating the message's `Component` tree pollutes chat logs, clipboard copies, persistent storage, and mods that inspect message structure.

**Message stacking** keeps the underlying chat message unmodified and stores stack state (count, first-seen time, and stacked signatures) as side metadata. The **stack counter** is synthesized only when building display lines for rendering, and persisted in its own metadata fields rather than inside the message text.

## Considered Options

- Mutating the incoming `Component` in `ChatComponent#addMessage` (as Compact Chat and Chat Patches do). Simple to wrap, but leaks the counter into chat logs, copied text, saved history, and third-party mods that parse components (such as Chat Heads or waypoint shares), and forces full re-wrapping or brittle component-tree restructuring.
- Drawing the counter only during final HUD rendering without participating in line wrapping. Avoids mutating line data, but overflows the chat box or overlaps adjacent HUD elements when a line already fills the chat width.

## Consequences

- Chat logs, message copies, and stored `Component` payloads stay clean without counter suffixes.
- Line wrapping accounts for the **stack counter** width using vanilla wrapping rules and updates only the affected message's display lines instead of refreshing the entire chat history.
- Template or toggle changes do not require rewriting stored message components.
- Each supported Minecraft version (`26.4`, `26.1.2`, `1.21.1`) uses a thin adapter between messages and wrapped display lines, while equivalence checking, **lookback window** matching, and template formatting stay version-agnostic.

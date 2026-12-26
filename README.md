# Spell X-Ray

Lightweight client-side Fabric mod for Minecraft 26.2.

## Controls
- **X** — Toggle X-Ray.
- **B** — Toggle Block ESP.

## Configuration
Edit `config/spell-xray.json` while Minecraft is closed:
- `visibleBlocks`: block IDs that remain visible with X-Ray enabled.
- `espBlocks`: block IDs that receive ESP outlines.
- `espRange`: horizontal scan range (clamped to 4–32 blocks).
- `hiddenOpacity`: reserved for a future translucent-block mode; the current X-Ray mode hides unselected block models completely.

Both block lists accept Minecraft IDs such as `minecraft:diamond_ore`, `minecraft:deepslate_diamond_ore`, and `minecraft:ancient_debris`. Changes persist in the config file.

## Current behavior and limitations
- X-Ray filters block models using the 26.2 block-model resolver. Fluids and special renderers may remain visible.
- Block ESP draws always-on-top outlines for selected blocks within the configured scan range.
- The current build uses file-based configuration; an in-game searchable settings screen and adjustable per-block colors/opacity are not included yet.

## Build
Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Java 25, Gradle 9.9.0.

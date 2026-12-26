# Spell X-Ray

Lightweight client-side Fabric mod for Minecraft 26.2.

## Controls
- **X** — Toggle X-Ray.
- **B** — Toggle Block ESP (ESP rendering is not yet included in this initial build).

## X-Ray block selection
Edit `config/spell-xray.json` while Minecraft is closed. The `visibleBlocks` array contains the block IDs that remain visible while X-Ray is enabled. Add or remove IDs such as `minecraft:diamond_ore` and `minecraft:ancient_debris`.

The initial renderer hides unselected block models. Fluids and non-model renderers are not filtered. The opacity value is stored for the planned translucent rendering mode but is not yet applied.

## Build
Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Java 25, Gradle 9.9.0.

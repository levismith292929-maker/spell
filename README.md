# Spell X-Ray

Client-side Fabric utility for Minecraft 26.2.

## Controls
- **X** — Toggle X-Ray.
- **B** — Toggle block ESP.
- **V** — Toggle entity ESP.
- **G** — Open the in-game settings screen.

## In-game settings
Open the settings with **G**:
- **X-Ray tab:** searchable block registry selector and hidden-block opacity control.
- **Block ESP tab:** searchable block selector, outline/tracer/both display mode, color presets, scan range, and line width.
- **Entity ESP tab:** searchable entity-type selector, line color, line width, name/distance labels, and range up to **500 blocks**.

All selections and settings are saved to `config/spell-xray.json`.

## Entity ESP details
Entity ESP draws a through-wall line from the player's eye position to the center of each selected, currently loaded entity within the configured radius. It can also display the entity's name and distance. The 500-block setting is a maximum radius, not a guarantee that entities outside the server's tracking range will be available to the client.

## Current rendering limitations
- X-Ray currently hides unselected block models completely. The opacity setting is stored and displayed in the settings screen, but fractional opacity is not yet applied to terrain rendering.
- Block ESP scans a bounded local region (up to 32 blocks) for performance. Its display mode can show block outlines, tracer lines from the player, or both.
- Entity ESP only works for entities currently loaded/tracked by the client.
- Some special block renderers and fluids may not be affected by the X-Ray model filter.

## Build
Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Java 25, Gradle 9.9.0.

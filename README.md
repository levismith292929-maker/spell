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

## X-Ray rendering
X-Ray applies a quad transform inside Fabric Indigo's `AltModelBlockRendererImpl`, the renderer used by Fabric API's patched terrain tessellation path. Unselected block-model quads are moved to the translucent terrain layer and have their alpha scaled by the opacity setting. The transform is stacked on the quad emitter only for hidden blocks and is removed after each block is tessellated. Vanilla face culling is retained between adjacent hidden blocks, so internal faces are not deliberately emitted. Hidden blocks are excluded from solid-section occlusion while X-Ray is active, allowing the section visibility graph to see through hidden terrain; selected visible blocks remain solid occluders. Faces of selected visible blocks are kept when adjacent to hidden blocks. Chunk geometry is invalidated when X-Ray is toggled or its settings change, by rebuilding the entire level renderer so both chunk meshes and the section-visibility graph return to the current mode.

Fluids and special block renderers that do not use the ordinary block-model terrain path may remain unaffected. Third-party rendering-mod compatibility still needs in-game verification.

## Entity ESP details
Entity ESP draws a through-wall line from the player's eye position to the center of each selected, currently loaded entity within the configured radius. It can also display the entity's name and distance. The 500-block setting is a maximum radius, not a guarantee that entities outside the server's tracking range will be available to the client.

## Performance notes
Block ESP uses a throttled local scan (at most twice per second), reuses a mutable scan position, and caches selected block types so it does not create a registry identifier string for every block checked. Merged outline geometry is only rebuilt when outline rendering is selected. Entity distance calculations are only performed when distance labels are enabled. These changes reduce the mod's own CPU and allocation overhead; actual frame-rate gains depend on the world, render distance, and which ESP features are enabled.

## Block ESP details
Block ESP scans a bounded local region (up to 32 blocks) for performance. Its display mode can show block outlines, tracer lines from the player, or both.

## Build
Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Java 25, Gradle 9.9.0.

package dev.qwdad.spell;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class SpellSettingsScreen extends Screen {
    private enum Tab { XRAY, BLOCK_ESP, ENTITY_ESP }
    private Tab tab = Tab.XRAY;
    private EditBox search;
    private final List<Button> itemButtons = new ArrayList<>();
    private int page = 0;
    private int selectedEntityGroup = 0;
    private float initialXrayOpacity;
    private static final int PAGE_SIZE = 5;

    public SpellSettingsScreen() { super(Component.literal("Spell X-Ray Settings")); }

    @Override
    protected void init() {
        initialXrayOpacity = SpellConfig.hiddenOpacity;
        int left = width / 2 - 190;
        addRenderableWidget(Button.builder(Component.literal("X-Ray"), b -> switchTab(Tab.XRAY))
                .bounds(left, 28, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Block ESP"), b -> switchTab(Tab.BLOCK_ESP))
                .bounds(left + 96, 28, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Entity ESP"), b -> switchTab(Tab.ENTITY_ESP))
                .bounds(left + 192, 28, 90, 20).build());

        if (tab == Tab.XRAY) {
            addRenderableWidget(Button.builder(Component.literal("X-Ray: " + (SpellConfig.xrayEnabled ? "ON" : "OFF")),
                    b -> { SpellConfig.xrayEnabled = !SpellConfig.xrayEnabled; SpellConfig.save();
                        SpellClient.refreshXrayGeometry(net.minecraft.client.Minecraft.getInstance());
                        b.setMessage(Component.literal("X-Ray: " + (SpellConfig.xrayEnabled ? "ON" : "OFF"))); })
                    .bounds(left, 56, 120, 20).build());
            addRenderableWidget(new AbstractSliderButton(left + 130, 56, 250, 20,
                    Component.literal("Hidden block opacity"), SpellConfig.hiddenOpacity) {
                @Override protected void updateMessage() {
                    setMessage(Component.literal("Hidden block opacity: " + Math.round(value * 100) + "%"));
                }
                @Override protected void applyValue() {
                    SpellConfig.hiddenOpacity = (float) value;
                    SpellConfig.save();
                }
            });
        } else if (tab == Tab.BLOCK_ESP) {
            addRenderableWidget(Button.builder(Component.literal("Block ESP: " + (SpellConfig.espEnabled ? "ON" : "OFF")),
                    b -> { SpellConfig.espEnabled = !SpellConfig.espEnabled; SpellConfig.save();
                        b.setMessage(Component.literal("Block ESP: " + (SpellConfig.espEnabled ? "ON" : "OFF"))); })
                    .bounds(left, 56, 185, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Color: " + SpellConfig.espColorName),
                    b -> { SpellConfig.cycleEspColor(); b.setMessage(Component.literal("Color: " + SpellConfig.espColorName)); })
                    .bounds(left + 195, 56, 185, 20).build());
            addRenderableWidget(new AbstractSliderButton(left + 195, 82, 185, 20,
                    Component.literal("Block range"), (SpellConfig.espRange - 4) / 28.0) {
                @Override protected void updateMessage() { setMessage(Component.literal("Block range: " + (4 + Math.round((float) value * 28)))); }
                @Override protected void applyValue() { SpellConfig.espRange = 4 + Math.round((float) value * 28); SpellConfig.save(); }
            });
            addRenderableWidget(new AbstractSliderButton(left, 82, 185, 20,
                    Component.literal("Block line width"), (SpellConfig.blockLineWidth - 1.0f) / 5.0) {
                @Override protected void updateMessage() { setMessage(Component.literal("Block line width: " + String.format("%.1f", 1.0 + value * 5.0))); }
                @Override protected void applyValue() { SpellConfig.blockLineWidth = (float) (1.0 + value * 5.0); SpellConfig.save(); }
            });
            addRenderableWidget(Button.builder(Component.literal("Display: " + SpellConfig.blockEspMode),
                    b -> {
                        SpellConfig.blockEspMode = switch (SpellConfig.blockEspMode) {
                            case "OUTLINE" -> "TRACER";
                            case "TRACER" -> "BOTH";
                            default -> "OUTLINE";
                        };
                        SpellConfig.save();
                        b.setMessage(Component.literal("Display: " + SpellConfig.blockEspMode));
                    }).bounds(left, 108, 380, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Entity lines: " + (SpellConfig.entityEspEnabled ? "ON" : "OFF")),
                    b -> { SpellConfig.entityEspEnabled = !SpellConfig.entityEspEnabled; SpellConfig.save();
                        b.setMessage(Component.literal("Entity lines: " + (SpellConfig.entityEspEnabled ? "ON" : "OFF"))); })
                    .bounds(left, 56, 185, 20).build());
            addRenderableWidget(new AbstractSliderButton(left + 195, 56, 185, 20,
                    Component.literal("Entity range"), (SpellConfig.entityEspRange - 16) / 484.0) {
                @Override protected void updateMessage() { setMessage(Component.literal("Range: " + (16 + Math.round((float) value * 484)) + " blocks")); }
                @Override protected void applyValue() { SpellConfig.entityEspRange = 16 + Math.round((float) value * 484); SpellConfig.save(); }
            });
            addRenderableWidget(new AbstractSliderButton(left + 195, 82, 185, 20,
                    Component.literal("Entity line width"), (SpellConfig.entityLineWidth - 1.0f) / 5.0) {
                @Override protected void updateMessage() { setMessage(Component.literal("Line width: " + String.format("%.1f", 1.0 + value * 5.0))); }
                @Override protected void applyValue() { SpellConfig.entityLineWidth = (float) (1.0 + value * 5.0); SpellConfig.save(); }
            });
            addRenderableWidget(Button.builder(Component.literal("Names: " + (SpellConfig.entityShowNames ? "ON" : "OFF")),
                    b -> { SpellConfig.entityShowNames = !SpellConfig.entityShowNames; SpellConfig.save();
                        b.setMessage(Component.literal("Names: " + (SpellConfig.entityShowNames ? "ON" : "OFF"))); })
                    .bounds(left, 108, 185, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Distance: " + (SpellConfig.entityShowDistance ? "ON" : "OFF")),
                    b -> { SpellConfig.entityShowDistance = !SpellConfig.entityShowDistance; SpellConfig.save();
                        b.setMessage(Component.literal("Distance: " + (SpellConfig.entityShowDistance ? "ON" : "OFF"))); })
                    .bounds(left + 195, 108, 185, 20).build());
            addRenderableWidget(new AbstractSliderButton(left, 134, 380, 20,
                    Component.literal("Tracer distance"), (SpellConfig.entityTracerRange - 16) / 112.0) {
                @Override protected void updateMessage() {
                    setMessage(Component.literal("Tracer distance: " + (16 + Math.round((float) value * 112)) + " blocks"));
                }
                @Override protected void applyValue() {
                    SpellConfig.entityTracerRange = 16 + Math.round((float) value * 112);
                    SpellConfig.save();
                }
            });

            for (int group = 0; group < 3; group++) {
                final int index = group;
                addRenderableWidget(Button.builder(Component.literal((selectedEntityGroup == group ? "> " : "") + "Group " + (group + 1)),
                        b -> { selectedEntityGroup = index; page = 0; rebuildWidgets(); })
                        .bounds(left + group * 128, 162, 124, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Group " + (selectedEntityGroup + 1) + " color: " + SpellConfig.entityGroupColorNames[selectedEntityGroup]),
                    b -> { SpellConfig.cycleEntityGroupColor(selectedEntityGroup);
                        b.setMessage(Component.literal("Group " + (selectedEntityGroup + 1) + " color: " + SpellConfig.entityGroupColorNames[selectedEntityGroup])); })
                    .bounds(left, 184, 380, 20).build());
        }

        int searchY = tab == Tab.ENTITY_ESP ? 210 : (tab == Tab.BLOCK_ESP ? 136 : 110);
        search = new EditBox(font, left, searchY, 380, 20, Component.literal("Search"));
        search.setHint(Component.literal(tab == Tab.ENTITY_ESP ? "Search entity IDs..." : "Search block IDs..."));
        search.setResponder(value -> { page = 0; refreshItemButtons(); });
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> {
            page = Math.max(0, page - 1); refreshItemButtons();
        }).bounds(left, height - 34, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> {
            page++; refreshItemButtons();
        }).bounds(left + 86, height - 34, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(left + 280, height - 34, 100, 20).build());
        refreshItemButtons();
    }

    private void switchTab(Tab next) { tab = next; page = 0; rebuildWidgets(); }

    private void refreshItemButtons() {
        for (Button button : itemButtons) removeWidget(button);
        itemButtons.clear();
        String query = search == null ? "" : search.getValue().toLowerCase();
        List<String> ids = (tab == Tab.ENTITY_ESP ? BuiltInRegistries.ENTITY_TYPE.keySet() : BuiltInRegistries.BLOCK.keySet())
                .stream().map(Identifier::toString).filter(id -> id.toLowerCase().contains(query))
                .sorted(Comparator.naturalOrder()).toList();
        int pages = Math.max(1, (ids.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, pages - 1);
        Set<String> selected = switch (tab) {
            case XRAY -> SpellConfig.visibleBlocks;
            case BLOCK_ESP -> SpellConfig.espBlocks;
            case ENTITY_ESP -> SpellConfig.entityGroups[selectedEntityGroup];
        };
        int left = width / 2 - 190;
        int start = page * PAGE_SIZE;
        int yStart = tab == Tab.ENTITY_ESP ? 238 : (tab == Tab.BLOCK_ESP ? 184 : 164);
        for (int i = start; i < Math.min(ids.size(), start + PAGE_SIZE); i++) {
            String id = ids.get(i);
            Button button = Button.builder(Component.literal((selected.contains(id) ? "[x] " : "[ ] ") + id),
                    b -> {
                        if (!selected.add(id)) {
                            selected.remove(id);
                        } else if (tab == Tab.ENTITY_ESP) {
                            for (int group = 0; group < 3; group++) {
                                if (group != selectedEntityGroup) SpellConfig.entityGroups[group].remove(id);
                            }
                        }
                        if (tab == Tab.ENTITY_ESP) SpellEsp.invalidateEntityGroupCache();
                        SpellConfig.save();
                        if (tab == Tab.XRAY) SpellClient.refreshXrayGeometry(net.minecraft.client.Minecraft.getInstance());
                        refreshItemButtons();
                    })
                    .bounds(left, yStart + (i - start) * 22, 380, 20).build();
            itemButtons.add(addRenderableWidget(button));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        String mode = switch (tab) {
            case XRAY -> "Select blocks that remain visible through terrain";
            case BLOCK_ESP -> "Select blocks and choose outline, tracer, or both";
            case ENTITY_ESP -> "Select entity types; only loaded entities within range are shown";
        };
        if (tab != Tab.ENTITY_ESP) {
            graphics.centeredText(font, Component.literal(mode), width / 2, tab == Tab.BLOCK_ESP ? 160 : 140, 0xFFB8C8D8);
        }
        graphics.text(font, Component.literal("Page " + (page + 1)), width / 2 - 20, height - 48, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        SpellConfig.save();
        if (Float.compare(initialXrayOpacity, SpellConfig.hiddenOpacity) != 0) {
            SpellClient.refreshXrayGeometry(net.minecraft.client.Minecraft.getInstance());
        }
        super.onClose();
    }
}

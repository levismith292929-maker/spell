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
    private enum Tab { XRAY, ESP }
    private Tab tab = Tab.XRAY;
    private EditBox search;
    private final List<Button> blockButtons = new ArrayList<>();
    private int page = 0;
    private static final int PAGE_SIZE = 8;
    private AbstractSliderButton opacitySlider;

    public SpellSettingsScreen() {
        super(Component.literal("Spell X-Ray Settings"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 190;
        addRenderableWidget(Button.builder(Component.literal("X-Ray"), b -> {
            tab = Tab.XRAY; page = 0; rebuildWidgets();
        }).bounds(left, 28, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Block ESP"), b -> {
            tab = Tab.ESP; page = 0; rebuildWidgets();
        }).bounds(left + 96, 28, 90, 20).build());

        search = new EditBox(font, left, 56, 270, 20, Component.literal("Search blocks"));
        search.setHint(Component.literal("Search block IDs..."));
        search.setResponder(value -> { page = 0; refreshBlockButtons(); });
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> {
            page = Math.max(0, page - 1); refreshBlockButtons();
        }).bounds(left, height - 34, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> {
            page++; refreshBlockButtons();
        }).bounds(left + 86, height - 34, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(left + 280, height - 34, 100, 20).build());

        if (tab == Tab.XRAY) {
            opacitySlider = new AbstractSliderButton(left + 190, 28, 190, 20,
                    Component.literal("Hidden block opacity"), SpellConfig.hiddenOpacity) {
                private void sync() {
                    setMessage(Component.literal("Hidden block opacity: " + Math.round(value * 100) + "%"));
                }
                @Override protected void updateMessage() { sync(); }
                @Override protected void applyValue() {
                    SpellConfig.hiddenOpacity = (float) value;
                    SpellConfig.save();
                }
            };
            opacitySlider.setMessage(Component.literal("Hidden block opacity: " +
                    Math.round(SpellConfig.hiddenOpacity * 100) + "%"));
            addRenderableWidget(opacitySlider);
        } else {
            addRenderableWidget(Button.builder(Component.literal("ESP color: " + SpellConfig.espColorName),
                    b -> { SpellConfig.cycleEspColor(); b.setMessage(Component.literal("ESP color: " + SpellConfig.espColorName)); })
                    .bounds(left + 194, 28, 186, 20).build());
        }
        refreshBlockButtons();
    }

    private void refreshBlockButtons() {
        for (Button button : blockButtons) removeWidget(button);
        blockButtons.clear();
        String query = search == null ? "" : search.getValue().toLowerCase();
        List<String> ids = BuiltInRegistries.BLOCK.keySet().stream()
                .map(Identifier::toString)
                .filter(id -> id.toLowerCase().contains(query))
                .sorted(Comparator.naturalOrder()).toList();
        int pages = Math.max(1, (ids.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, pages - 1);
        Set<String> selected = tab == Tab.XRAY ? SpellConfig.visibleBlocks : SpellConfig.espBlocks;
        int left = width / 2 - 190;
        int start = page * PAGE_SIZE;
        for (int i = start; i < Math.min(ids.size(), start + PAGE_SIZE); i++) {
            String id = ids.get(i);
            Button button = Button.builder(Component.literal((selected.contains(id) ? "[x] " : "[ ] ") + id),
                    b -> {
                        if (!selected.add(id)) selected.remove(id);
                        SpellConfig.save();
                        refreshBlockButtons();
                    }).bounds(left, 84 + (i - start) * 20, 380, 18).build();
            blockButtons.add(addRenderableWidget(button));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        String mode = tab == Tab.XRAY ? "Choose blocks that remain visible through terrain" :
                "Choose blocks that receive through-wall ESP outlines";
        graphics.centeredText(font, Component.literal(mode), width / 2, 74, 0xFFB8C8D8);
        graphics.text(font, Component.literal("Page " + (page + 1)), width / 2 - 20, height - 48, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        SpellConfig.save();
        super.onClose();
    }
}

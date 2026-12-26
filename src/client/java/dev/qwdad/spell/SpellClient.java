package dev.qwdad.spell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class SpellClient implements ClientModInitializer {
    public static KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("spell", "main"));
    private static KeyMapping toggleXray;
    private static KeyMapping toggleEsp;

    @Override
    public void onInitializeClient() {
        SpellConfig.load();
        toggleXray = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spell.toggle_xray", GLFW.GLFW_KEY_X, CATEGORY));
        toggleEsp = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spell.toggle_esp", GLFW.GLFW_KEY_B, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleXray.consumeClick()) {
                SpellConfig.xrayEnabled = !SpellConfig.xrayEnabled;
                SpellConfig.save();
                notify(client, "X-Ray", SpellConfig.xrayEnabled);
            }
            while (toggleEsp.consumeClick()) {
                SpellConfig.espEnabled = !SpellConfig.espEnabled;
                SpellConfig.save();
                notify(client, "Block ESP", SpellConfig.espEnabled);
            }
        });
    }

    private static void notify(Minecraft client, String feature, boolean enabled) {
        if (client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal(feature + (enabled ? " enabled" : " disabled")),
                    true);
        }
    }
}

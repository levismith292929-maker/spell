package dev.qwdad.spell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import dev.qwdad.spell.SpellEsp;

public final class SpellClient implements ClientModInitializer {
    public static KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("spell", "main"));
    private static KeyMapping toggleXray;
    private static KeyMapping toggleEsp;
    private static KeyMapping openSettings;
    private static KeyMapping toggleEntityEsp;
    private static int xrayRefreshTicks = -1;

    @Override
    public void onInitializeClient() {
        SpellConfig.load();
        SpellEsp.register();
        toggleXray = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.spell.toggle_xray", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY));
        toggleEsp = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.spell.toggle_esp", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY));
        openSettings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.spell.open_settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        toggleEntityEsp = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.spell.toggle_entity_esp", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SpellEsp.tick(client);
            if (xrayRefreshTicks > 0 && --xrayRefreshTicks == 0) {
                invalidateXrayGeometry(client);
            }
            while (toggleXray.consumeClick()) {
                SpellConfig.xrayEnabled = !SpellConfig.xrayEnabled;
                SpellConfig.save();
                refreshXrayGeometry(client);
                notify(client, "X-Ray", SpellConfig.xrayEnabled);
            }
            while (openSettings.consumeClick()) {
                client.gui.setScreen(new SpellSettingsScreen());
            }
            while (toggleEntityEsp.consumeClick()) {
                SpellConfig.entityEspEnabled = !SpellConfig.entityEspEnabled;
                SpellConfig.save();
                notify(client, "Entity ESP", SpellConfig.entityEspEnabled);
            }
            while (toggleEsp.consumeClick()) {
                SpellConfig.espEnabled = !SpellConfig.espEnabled;
                SpellConfig.save();
                notify(client, "Block ESP", SpellConfig.espEnabled);
            }
        });
    }

    public static void refreshXrayGeometry(Minecraft client) {
        if (client.level == null || client.player == null) return;
        invalidateXrayGeometry(client);
        // Chunk compilation is asynchronous. A task started before the toggle can finish
        // after the first invalidation and upload a mesh built with the previous X-Ray state.
        // Schedule one more rebuild after those in-flight tasks have had time to finish.
        xrayRefreshTicks = 10;
    }

    private static void invalidateXrayGeometry(Minecraft client) {
        if (client.level == null || client.player == null) return;
        client.levelRenderer.invalidateCompiledGeometry(
                client.level, client.options, client.gameRenderer.mainCamera(), client.getBlockColors());
    }

    private static void notify(Minecraft client, String feature, boolean enabled) {
        if (client.player != null) {
            client.player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(feature + (enabled ? " enabled" : " disabled"))
            );
        }
    }
}

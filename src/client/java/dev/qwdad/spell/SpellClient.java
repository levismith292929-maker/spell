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
        // X-Ray changes both chunk meshes and the section-visibility graph. A mesh-only
        // invalidation can leave sections hidden after X-Ray is disabled, so rebuild the
        // entire level renderer to restore vanilla visibility and geometry.
        client.levelExtractor.allChanged();
    }

    private static void notify(Minecraft client, String feature, boolean enabled) {
        if (client.player != null) {
            client.player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(feature + (enabled ? " enabled" : " disabled"))
            );
        }
    }
}

package dev.qwdad.spell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public final class SpellConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("spell-xray.json");

    public static boolean xrayEnabled = false;
    public static boolean espEnabled = false;
    public static float hiddenOpacity = 0.0f;
    public static int espRange = 24;
        int espColor = 0xFF42E8FF;
        String espColorName = "Cyan";
    public static int espColor = 0xFF42E8FF;
    public static String espColorName = "Cyan";

    public static void cycleEspColor() {
        int[][] colors = {{0xFF42E8FF, 0xFFFF5555, 0xFF55FF77, 0xFFFFD54F, 0xFFCC77FF}};
        String[] names = {"Cyan", "Red", "Green", "Gold", "Purple"};
        int next = 0;
        for (int i = 0; i < colors[0].length; i++) if (colors[0][i] == espColor) next = (i + 1) % colors[0].length;
        espColor = colors[0][next]; espColorName = names[next]; save();
    }
    public static Set<String> visibleBlocks = new LinkedHashSet<>(Set.of(
            "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
            "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
            "minecraft:gold_ore", "minecraft:deepslate_gold_ore",
            "minecraft:iron_ore", "minecraft:deepslate_iron_ore",
            "minecraft:ancient_debris", "minecraft:lapis_ore",
            "minecraft:deepslate_lapis_ore", "minecraft:redstone_ore",
            "minecraft:deepslate_redstone_ore", "minecraft:copper_ore",
            "minecraft:deepslate_copper_ore", "minecraft:coal_ore",
            "minecraft:deepslate_coal_ore"
    ));
    public static Set<String> espBlocks = new LinkedHashSet<>(visibleBlocks);

    private SpellConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data data = GSON.fromJson(Files.readString(FILE), Data.class);
                if (data != null) {
                    xrayEnabled = data.xrayEnabled;
                    espEnabled = data.espEnabled;
                    hiddenOpacity = Math.max(0.0f, Math.min(1.0f, data.hiddenOpacity));
                    espRange = Math.max(4, Math.min(128, data.espRange));
                    espColor = data.espColor == 0 ? 0xFF42E8FF : data.espColor;
                    espColorName = data.espColorName == null ? "Cyan" : data.espColorName;
                    if (data.visibleBlocks != null) visibleBlocks = new LinkedHashSet<>(data.visibleBlocks);
                    if (data.espBlocks != null) espBlocks = new LinkedHashSet<>(data.espBlocks);
                }
            } else save();
        } catch (Exception e) {
            System.err.println("[Spell] Could not load config: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Data data = new Data();
            data.xrayEnabled = xrayEnabled;
            data.espEnabled = espEnabled;
            data.hiddenOpacity = hiddenOpacity;
            data.espRange = espRange;
            data.espColor = espColor;
            data.espColorName = espColorName;
            data.visibleBlocks = visibleBlocks;
            data.espBlocks = espBlocks;
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(data));
        } catch (Exception e) {
            System.err.println("[Spell] Could not save config: " + e.getMessage());
        }
    }

    private static final class Data {
        boolean xrayEnabled;
        boolean espEnabled;
        float hiddenOpacity = 0.0f;
        int espRange = 24;
        Set<String> visibleBlocks;
        Set<String> espBlocks;
    }
}

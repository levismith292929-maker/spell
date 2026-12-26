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
    public static float blockLineWidth = 2.0f;
    public static String blockEspMode = "OUTLINE";
    public static boolean entityEspEnabled = false;
    public static int entityEspRange = 500;
    public static int entityTracerRange = 64;
    public static int entityEspColor = 0xFFFF5555;
    public static String entityEspColorName = "Red";
    public static float entityLineWidth = 2.0f;
    public static boolean entityShowNames = true;
    public static boolean entityShowDistance = true;
    public static Set<String> espEntities = new LinkedHashSet<>(Set.of(
            "minecraft:player", "minecraft:zombie", "minecraft:skeleton", "minecraft:creeper",
            "minecraft:spider", "minecraft:enderman", "minecraft:villager", "minecraft:witch",
            "minecraft:pillager", "minecraft:iron_golem", "minecraft:cow", "minecraft:sheep",
            "minecraft:pig", "minecraft:chicken"
    ));

    public static void cycleEntityEspColor() {
        int[] colors = {0xFFFF5555, 0xFF42E8FF, 0xFF55FF77, 0xFFFFD54F, 0xFFCC77FF};
        String[] names = {"Red", "Cyan", "Green", "Gold", "Purple"};
        int next = 0;
        for (int i = 0; i < colors.length; i++) if (colors[i] == entityEspColor) next = (i + 1) % colors.length;
        entityEspColor = colors[next]; entityEspColorName = names[next]; save();
    }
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
                    espRange = Math.max(4, Math.min(32, data.espRange));
                    blockLineWidth = Math.max(1.0f, Math.min(6.0f, data.blockLineWidth));
                    blockEspMode = data.blockEspMode == null ? "OUTLINE" : data.blockEspMode;
                    if (!Set.of("OUTLINE", "TRACER", "BOTH").contains(blockEspMode)) blockEspMode = "OUTLINE";
                    entityEspEnabled = data.entityEspEnabled;
                    entityEspRange = Math.max(16, Math.min(500, data.entityEspRange));
                    entityTracerRange = Math.max(16, Math.min(128, data.entityTracerRange));
                    entityEspColor = data.entityEspColor == 0 ? 0xFFFF5555 : data.entityEspColor;
                    entityEspColorName = data.entityEspColorName == null ? "Red" : data.entityEspColorName;
                    entityLineWidth = Math.max(1.0f, Math.min(6.0f, data.entityLineWidth));
                    entityShowNames = data.entityShowNames;
                    entityShowDistance = data.entityShowDistance;
                    if (data.espEntities != null) espEntities = new LinkedHashSet<>(data.espEntities);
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
            data.blockLineWidth = blockLineWidth;
            data.blockEspMode = blockEspMode;
            data.entityEspEnabled = entityEspEnabled;
            data.entityEspRange = entityEspRange;
            data.entityTracerRange = entityTracerRange;
            data.entityEspColor = entityEspColor;
            data.entityEspColorName = entityEspColorName;
            data.entityLineWidth = entityLineWidth;
            data.entityShowNames = entityShowNames;
            data.entityShowDistance = entityShowDistance;
            data.espEntities = espEntities;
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
        float blockLineWidth = 2.0f;
        String blockEspMode = "OUTLINE";
        boolean entityEspEnabled;
        int entityEspRange = 500;
        int entityTracerRange = 64;
        int entityEspColor = 0xFFFF5555;
        String entityEspColorName = "Red";
        float entityLineWidth = 2.0f;
        boolean entityShowNames = true;
        boolean entityShowDistance = true;
        Set<String> espEntities;
        int espColor = 0xFF42E8FF;
        String espColorName = "Cyan";
        Set<String> visibleBlocks;
        Set<String> espBlocks;
    }
}

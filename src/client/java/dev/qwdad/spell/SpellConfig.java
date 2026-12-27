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
    private static final int CONFIG_VERSION = 4;

    private static final Set<String> DEFAULT_VISIBLE_BLOCKS = Set.of(
            "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
            "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
            "minecraft:gold_ore", "minecraft:deepslate_gold_ore",
            "minecraft:iron_ore", "minecraft:deepslate_iron_ore",
            "minecraft:ancient_debris", "minecraft:lapis_ore",
            "minecraft:deepslate_lapis_ore", "minecraft:redstone_ore",
            "minecraft:deepslate_redstone_ore", "minecraft:copper_ore",
            "minecraft:deepslate_copper_ore", "minecraft:coal_ore",
            "minecraft:deepslate_coal_ore"
    );
    private static final Set<String> DEFAULT_ENTITIES = Set.of(
            "minecraft:player", "minecraft:zombie", "minecraft:skeleton", "minecraft:creeper",
            "minecraft:spider", "minecraft:enderman", "minecraft:villager", "minecraft:witch",
            "minecraft:pillager", "minecraft:iron_golem", "minecraft:cow", "minecraft:sheep",
            "minecraft:pig", "minecraft:chicken"
    );

    // Feature toggles default OFF. Filter lists remain populated so enabling X-Ray works immediately.
    public static boolean xrayEnabled = false;
    public static boolean espEnabled = false;
    public static boolean entityEspEnabled = false;
    public static boolean entityShowNames = false;
    public static boolean entityShowDistance = false;

    public static float hiddenOpacity = 0.0f;
    public static int espRange = 24;
    public static float blockLineWidth = 2.0f;
    public static String blockEspMode = "OUTLINE";
    public static int entityEspRange = 500;
    public static int entityTracerRange = 64;
    public static int entityEspColor = 0xFFFF5555;
    public static String entityEspColorName = "Red";
    public static float entityLineWidth = 2.0f;
    // Three fixed entity ESP groups; group names are not user-editable.
    public static final int[] entityGroupColors = {0xFFFFD54F, 0xFF55AAFF, 0xFFFF6666};
    public static final String[] entityGroupColorNames = {"Yellow", "Blue", "Red"};
    @SuppressWarnings("unchecked")
    public static Set<String>[] entityGroups = new Set[] {
            new LinkedHashSet<>(DEFAULT_ENTITIES), new LinkedHashSet<>(), new LinkedHashSet<>()
    };

    public static int espColor = 0xFF42E8FF;
    public static String espColorName = "Cyan";
    public static Set<String> visibleBlocks = new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS);
    public static Set<String> espBlocks = new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS);

    private SpellConfig() {}

    public static void cycleEntityEspColor() {
        int[] colors = {0xFFFF5555, 0xFF42E8FF, 0xFF55FF77, 0xFFFFD54F, 0xFFCC77FF};
        String[] names = {"Red", "Cyan", "Green", "Gold", "Purple"};
        int next = 0;
        for (int i = 0; i < colors.length; i++) if (colors[i] == entityEspColor) next = (i + 1) % colors.length;
        entityEspColor = colors[next];
        entityEspColorName = names[next];
        save();
    }

    public static void cycleEntityGroupColor(int group) {
        if (group < 0 || group >= 3) return;
        int[] colors = {0xFFFFD54F, 0xFF55AAFF, 0xFFFF6666, 0xFF55FF77, 0xFFCC77FF, 0xFFFFFFFF};
        String[] names = {"Yellow", "Blue", "Red", "Green", "Purple", "White"};
        int next = 0;
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == entityGroupColors[group]) next = (i + 1) % colors.length;
        }
        entityGroupColors[group] = colors[next];
        entityGroupColorNames[group] = names[next];
        save();
    }

    public static void cycleEspColor() {
        int[] colors = {0xFF42E8FF, 0xFFFF5555, 0xFF55FF77, 0xFFFFD54F, 0xFFCC77FF};
        String[] names = {"Cyan", "Red", "Green", "Gold", "Purple"};
        int next = 0;
        for (int i = 0; i < colors.length; i++) if (colors[i] == espColor) next = (i + 1) % colors.length;
        espColor = colors[next];
        espColorName = names[next];
        save();
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                save();
                return;
            }

            Data data = GSON.fromJson(Files.readString(FILE), Data.class);
            if (data == null) {
                save();
                return;
            }

            xrayEnabled = data.xrayEnabled;
            espEnabled = data.espEnabled;
            entityEspEnabled = data.entityEspEnabled;
            entityShowNames = data.entityShowNames;
            entityShowDistance = data.entityShowDistance;
            hiddenOpacity = Math.max(0.0f, Math.min(1.0f, data.hiddenOpacity));
            espRange = Math.max(4, Math.min(32, data.espRange));
            blockLineWidth = Math.max(1.0f, Math.min(6.0f, data.blockLineWidth));
            blockEspMode = data.blockEspMode == null ? "OUTLINE" : data.blockEspMode;
            if (!Set.of("OUTLINE", "TRACER", "BOTH").contains(blockEspMode)) blockEspMode = "OUTLINE";
            entityEspRange = Math.max(16, Math.min(500, data.entityEspRange));
            entityTracerRange = Math.max(16, Math.min(128, data.entityTracerRange));
            entityEspColor = data.entityEspColor == 0 ? 0xFFFF5555 : data.entityEspColor;
            entityEspColorName = data.entityEspColorName == null ? "Red" : data.entityEspColorName;
            entityLineWidth = Math.max(1.0f, Math.min(6.0f, data.entityLineWidth));
            espColor = data.espColor == 0 ? 0xFF42E8FF : data.espColor;
            espColorName = data.espColorName == null ? "Cyan" : data.espColorName;

            visibleBlocks = data.visibleBlocks == null
                    ? new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS) : new LinkedHashSet<>(data.visibleBlocks);
            espBlocks = data.espBlocks == null
                    ? new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS) : new LinkedHashSet<>(data.espBlocks);
            if (data.entityGroups != null && data.entityGroups.length == 3) {
                for (int i = 0; i < 3; i++) {
                    entityGroups[i] = data.entityGroups[i] == null
                            ? new LinkedHashSet<>() : new LinkedHashSet<>(data.entityGroups[i]);
                }
            } else {
                // Migrate the previous single entity filter into Group 1.
                entityGroups[0] = data.espEntities == null
                        ? new LinkedHashSet<>(DEFAULT_ENTITIES) : new LinkedHashSet<>(data.espEntities);
                entityGroups[1] = new LinkedHashSet<>();
                entityGroups[2] = new LinkedHashSet<>();
            }
            if (data.entityGroupColors != null && data.entityGroupColors.length == 3) {
                System.arraycopy(data.entityGroupColors, 0, entityGroupColors, 0, 3);
            }
            if (data.entityGroupColorNames != null && data.entityGroupColorNames.length == 3) {
                System.arraycopy(data.entityGroupColorNames, 0, entityGroupColorNames, 0, 3);
            }

            // Version 2 accidentally emptied the filters while turning features off.
            // Restore standard filters only when empty; preserve any custom non-empty selections.
            if (data.configVersion < CONFIG_VERSION) {
                xrayEnabled = false;
                espEnabled = false;
                entityEspEnabled = false;
                entityShowNames = false;
                entityShowDistance = false;
                if (visibleBlocks.isEmpty()) visibleBlocks = new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS);
                if (espBlocks.isEmpty()) espBlocks = new LinkedHashSet<>(DEFAULT_VISIBLE_BLOCKS);
                if (entityGroups[0].isEmpty() && entityGroups[1].isEmpty() && entityGroups[2].isEmpty()) {
                    entityGroups[0] = new LinkedHashSet<>(DEFAULT_ENTITIES);
                }
            }
            save();
        } catch (Exception e) {
            System.err.println("[Spell] Could not load config: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Data data = new Data();
            data.configVersion = CONFIG_VERSION;
            data.xrayEnabled = xrayEnabled;
            data.espEnabled = espEnabled;
            data.entityEspEnabled = entityEspEnabled;
            data.entityShowNames = entityShowNames;
            data.entityShowDistance = entityShowDistance;
            data.hiddenOpacity = hiddenOpacity;
            data.espRange = espRange;
            data.blockLineWidth = blockLineWidth;
            data.blockEspMode = blockEspMode;
            data.entityEspRange = entityEspRange;
            data.entityTracerRange = entityTracerRange;
            data.entityEspColor = entityEspColor;
            data.entityEspColorName = entityEspColorName;
            data.entityLineWidth = entityLineWidth;
            data.entityGroups = entityGroups;
            data.entityGroupColors = entityGroupColors;
            data.entityGroupColorNames = entityGroupColorNames;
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
        int configVersion;
        boolean xrayEnabled;
        boolean espEnabled;
        boolean entityEspEnabled;
        boolean entityShowNames;
        boolean entityShowDistance;
        float hiddenOpacity;
        int espRange = 24;
        float blockLineWidth = 2.0f;
        String blockEspMode = "OUTLINE";
        int entityEspRange = 500;
        int entityTracerRange = 64;
        int entityEspColor = 0xFFFF5555;
        String entityEspColorName = "Red";
        float entityLineWidth = 2.0f;
        Set<String> espEntities; // legacy field for migration
        Set<String>[] entityGroups;
        int[] entityGroupColors;
        String[] entityGroupColorNames;
        int espColor = 0xFF42E8FF;
        String espColorName = "Cyan";
        Set<String> visibleBlocks;
        Set<String> espBlocks;
    }
}

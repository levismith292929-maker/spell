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
    private static final int CONFIG_VERSION = 2;

    // Every feature and optional display toggle starts disabled.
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
    public static Set<String> espEntities = new LinkedHashSet<>();

    public static int espColor = 0xFF42E8FF;
    public static String espColorName = "Cyan";
    public static Set<String> visibleBlocks = new LinkedHashSet<>();
    public static Set<String> espBlocks = new LinkedHashSet<>();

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

            // One-time migration: clear previously preselected filters and optional toggles
            // so upgrading also gives the user a fully disabled starting configuration.
            if (data.configVersion < CONFIG_VERSION) {
                xrayEnabled = false;
                espEnabled = false;
                entityEspEnabled = false;
                entityShowNames = false;
                entityShowDistance = false;
                visibleBlocks.clear();
                espBlocks.clear();
                espEntities.clear();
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
            if (data.espEntities != null) espEntities = new LinkedHashSet<>(data.espEntities);
            espColor = data.espColor == 0 ? 0xFF42E8FF : data.espColor;
            espColorName = data.espColorName == null ? "Cyan" : data.espColorName;
            if (data.visibleBlocks != null) visibleBlocks = new LinkedHashSet<>(data.visibleBlocks);
            if (data.espBlocks != null) espBlocks = new LinkedHashSet<>(data.espBlocks);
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
        Set<String> espEntities;
        int espColor = 0xFF42E8FF;
        String espColorName = "Cyan";
        Set<String> visibleBlocks;
        Set<String> espBlocks;
    }
}

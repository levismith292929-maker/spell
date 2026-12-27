package dev.qwdad.spell;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gizmos.Gizmos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;

public final class SpellEsp {
    private static final List<BlockPos> VISIBLE = new ArrayList<>();
    private static final List<Segment> OUTLINE_EDGES = new ArrayList<>();
    private static final Set<String> CACHED_BLOCK_IDS = new HashSet<>();
    private static final Set<Block> CACHED_BLOCKS = new HashSet<>();
    private static int ticks;
    private static BlockPos lastScanOrigin;
    private static ClientLevel lastScanLevel;
    private static boolean outlineCacheDirty = true;
    private static final Map<EntityType<?>, Integer> ENTITY_GROUP_MASKS = new HashMap<>();
    private static boolean entityGroupCacheInitialized;
    @SuppressWarnings("unchecked")
    private static final Set<String>[] LAST_ENTITY_GROUPS = new Set[] {new HashSet<>(), new HashSet<>(), new HashSet<>()};

    private record Edge(int lineAxis, int planeAxis, int plane, int fixed, int start) {
        Segment segment() {
            int[] p = new int[3];
            p[lineAxis] = start;
            p[planeAxis] = plane;
            p[3 - lineAxis - planeAxis] = fixed;
            return new Segment(lineAxis, p[0], p[1], p[2]);
        }
    }

    private record Segment(int axis, int x, int y, int z) {
        Vec3 from() { return new Vec3(x, y, z); }
        Vec3 to() {
            return axis == 0 ? new Vec3(x + 1, y, z)
                    : axis == 1 ? new Vec3(x, y + 1, z)
                    : new Vec3(x, y, z + 1);
        }
    }

    private static void toggleFaceEdges(Set<Edge> edges, BlockPos pos, int normalAxis, int side) {
        int plane = coordinate(pos, normalAxis) + (side > 0 ? 1 : 0);
        int a = (normalAxis + 1) % 3;
        int b = (normalAxis + 2) % 3;
        int av = coordinate(pos, a);
        int bv = coordinate(pos, b);
        toggle(edges, new Edge(a, normalAxis, plane, bv, av));
        toggle(edges, new Edge(a, normalAxis, plane, bv + 1, av));
        toggle(edges, new Edge(b, normalAxis, plane, av, bv));
        toggle(edges, new Edge(b, normalAxis, plane, av + 1, bv));
    }

    private static void toggle(Set<Edge> edges, Edge edge) {
        if (!edges.add(edge)) edges.remove(edge);
    }

    private static int coordinate(BlockPos pos, int axis) {
        return axis == 0 ? pos.getX() : axis == 1 ? pos.getY() : pos.getZ();
    }

    private static List<Segment> buildMergedOutline(List<BlockPos> blocks) {
        Set<BlockPos> selected = new HashSet<>(blocks);
        Set<Edge> edges = new HashSet<>();
        for (BlockPos pos : blocks) {
            for (int axis = 0; axis < 3; axis++) {
                Direction negative = axis == 0 ? Direction.WEST : axis == 1 ? Direction.DOWN : Direction.NORTH;
                Direction positive = axis == 0 ? Direction.EAST : axis == 1 ? Direction.UP : Direction.SOUTH;
                if (!selected.contains(pos.relative(negative))) toggleFaceEdges(edges, pos, axis, -1);
                if (!selected.contains(pos.relative(positive))) toggleFaceEdges(edges, pos, axis, 1);
            }
        }
        Set<Segment> uniqueSegments = new HashSet<>();
        for (Edge edge : edges) uniqueSegments.add(edge.segment());
        return new ArrayList<>(uniqueSegments);
    }

    private SpellEsp() {}

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null || client.player == null) return;

            Vec3 cameraPos = context.levelState().cameraRenderState.pos;
            if (cameraPos == null) return;
            float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);

            if (SpellConfig.espEnabled) {
                boolean outline = SpellConfig.blockEspMode.equals("OUTLINE") || SpellConfig.blockEspMode.equals("BOTH");
                boolean tracer = SpellConfig.blockEspMode.equals("TRACER") || SpellConfig.blockEspMode.equals("BOTH");
                if (outline) {
                    for (Segment edge : OUTLINE_EDGES) {
                        Gizmos.line(edge.from(), edge.to(), SpellConfig.espColor, SpellConfig.blockLineWidth).setAlwaysOnTop();
                    }
                }
                if (tracer) {
                    double blockTracerRangeSq = (double) SpellConfig.espRange * SpellConfig.espRange;
                    for (BlockPos pos : VISIBLE) {
                        Vec3 target = Vec3.atCenterOf(pos);
                        if (cameraPos.distanceToSqr(target) > blockTracerRangeSq) continue;
                        Gizmos.line(cameraPos, target, SpellConfig.espColor, SpellConfig.blockLineWidth).setAlwaysOnTop();
                    }
                }
            }

            if (SpellConfig.entityEspEnabled) {
                refreshEntityGroupCache();
                double detectionRangeSq = (double) SpellConfig.entityEspRange * SpellConfig.entityEspRange;
                double tracerRangeSq = (double) SpellConfig.entityTracerRange * SpellConfig.entityTracerRange;
                boolean showDistance = SpellConfig.entityShowDistance;
                boolean showNames = SpellConfig.entityShowNames;
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (entity == client.player || entity.isRemoved() || entity.isSpectator()) continue;
                    int groupMask = ENTITY_GROUP_MASKS.getOrDefault(entity.getType(), 0);
                    if (groupMask == 0) continue;

                    double playerDistanceSq = client.player.distanceToSqr(entity);
                    if (playerDistanceSq > detectionRangeSq) continue;
                    int group = Integer.numberOfTrailingZeros(groupMask);
                    int color = SpellConfig.entityGroupColors[group];
                    Vec3 entityPos = entity.getPosition(partialTick);
                    Vec3 target = entityPos.add(0.0, entity.getBbHeight() * 0.5, 0.0);
                    if (cameraPos.distanceToSqr(target) <= tracerRangeSq) {
                        Gizmos.line(cameraPos, target, color, SpellConfig.entityLineWidth).setAlwaysOnTop();
                    }
                    if (showNames) {
                        Gizmos.billboardTextOverMob(entity, 0, entity.getName().getString(),
                                color, 0.025f).setAlwaysOnTop();
                    }
                    if (showDistance) {
                        double distance = Math.sqrt(playerDistanceSq);
                        Gizmos.billboardTextOverMob(entity, 1, String.format("%.1fm", distance),
                                0xFFFFFFFF, 0.02f).setAlwaysOnTop();
                    }
                }
            }
        });
    }

    private static void refreshEntityGroupCache() {
        boolean changed = false;
        for (int i = 0; i < 3; i++) {
            if (!LAST_ENTITY_GROUPS[i].equals(SpellConfig.entityGroups[i])) {
                LAST_ENTITY_GROUPS[i].clear();
                LAST_ENTITY_GROUPS[i].addAll(SpellConfig.entityGroups[i]);
                changed = true;
            }
        }
        if (!changed && entityGroupCacheInitialized) return;

        ENTITY_GROUP_MASKS.clear();
        for (int group = 0; group < 3; group++) {
            for (String id : SpellConfig.entityGroups[group]) {
                var identifier = net.minecraft.resources.Identifier.tryParse(id);
                if (identifier == null) continue;
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(identifier);
                if (type != null) ENTITY_GROUP_MASKS.merge(type, 1 << group, (a, b) -> a | b);
            }
        }
        entityGroupCacheInitialized = true;
    }

    private static void refreshSelectedBlocks() {
        if (CACHED_BLOCK_IDS.equals(SpellConfig.espBlocks)) return;
        CACHED_BLOCK_IDS.clear();
        CACHED_BLOCK_IDS.addAll(SpellConfig.espBlocks);
        CACHED_BLOCKS.clear();
        for (String id : CACHED_BLOCK_IDS) {
            var identifier = net.minecraft.resources.Identifier.tryParse(id);
            if (identifier == null) continue;
            Block block = BuiltInRegistries.BLOCK.getValue(identifier);
            if (block != null) CACHED_BLOCKS.add(block);
        }
    }

    public static void tick(Minecraft client) {
        if (!SpellConfig.espEnabled || client.level == null || client.player == null) {
            if (!VISIBLE.isEmpty() || !OUTLINE_EDGES.isEmpty()) {
                VISIBLE.clear();
                OUTLINE_EDGES.clear();
            }
            outlineCacheDirty = true;
            lastScanOrigin = null;
            lastScanLevel = null;
            return;
        }

        refreshSelectedBlocks();
        if (CACHED_BLOCKS.isEmpty()) {
            VISIBLE.clear();
            OUTLINE_EDGES.clear();
            outlineCacheDirty = true;
            return;
        }

        ClientLevel level = client.level;
        BlockPos origin = client.player.blockPosition();
        // Scan immediately on activation/world change, then cap expensive scans at twice per second.
        boolean firstScanOrWorldChange = lastScanOrigin == null || lastScanLevel != level;
        if (++ticks % 20 != 0 && !firstScanOrWorldChange) return;
        lastScanOrigin = origin.immutable();
        lastScanLevel = level;

        int range = Math.min(SpellConfig.espRange, 32);
        int vertical = Math.min(range, 16);
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int x = origin.getX() - range; x <= origin.getX() + range; x++) {
            for (int y = Math.max(level.getMinY(), origin.getY() - vertical);
                 y <= Math.min(level.getMaxY(), origin.getY() + vertical); y++) {
                for (int z = origin.getZ() - range; z <= origin.getZ() + range; z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (CACHED_BLOCKS.contains(state.getBlock())) found.add(cursor.immutable());
                }
            }
        }

        boolean blockResultsChanged = !VISIBLE.equals(found);
        if (blockResultsChanged) {
            VISIBLE.clear();
            VISIBLE.addAll(found);
            outlineCacheDirty = true;
        }
        boolean needsOutline = SpellConfig.blockEspMode.equals("OUTLINE") || SpellConfig.blockEspMode.equals("BOTH");
        // Keep cached outline geometry while in tracer-only mode; rebuild only after block results change.
        if (needsOutline && outlineCacheDirty) {
            OUTLINE_EDGES.clear();
            OUTLINE_EDGES.addAll(buildMergedOutline(found));
            outlineCacheDirty = false;
        }
    }
}

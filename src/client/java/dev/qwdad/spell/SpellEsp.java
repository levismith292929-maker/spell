package dev.qwdad.spell;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gizmos.Gizmos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SpellEsp {
    private static final List<BlockPos> VISIBLE = new ArrayList<>();
    private static final List<Segment> OUTLINE_EDGES = new ArrayList<>();
    private static int ticks;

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
                for (int side : new int[]{-1, 1}) {
                    BlockPos neighbor = pos.relative(axis == 0
                            ? (side < 0 ? net.minecraft.core.Direction.WEST : net.minecraft.core.Direction.EAST)
                            : axis == 1
                            ? (side < 0 ? net.minecraft.core.Direction.DOWN : net.minecraft.core.Direction.UP)
                            : (side < 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH));
                    if (!selected.contains(neighbor)) toggleFaceEdges(edges, pos, axis, side);
                }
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

            // Gizmos are collected during the render pass, so use that frame's extracted
            // camera position rather than the player's tick-time eye position. This also
            // stays correct in third-person and spectator camera modes.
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
                double detectionRangeSq = (double) SpellConfig.entityEspRange * SpellConfig.entityEspRange;
                double tracerRangeSq = (double) SpellConfig.entityTracerRange * SpellConfig.entityTracerRange;
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (entity == client.player || entity.isRemoved() || entity.isSpectator()) continue;
                    String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
                    if (!SpellConfig.espEntities.contains(id)) continue;

                    Vec3 entityPos = entity.getPosition(partialTick);
                    Vec3 target = entityPos.add(0.0, entity.getBbHeight() * 0.5, 0.0);
                    double distanceSq = cameraPos.distanceToSqr(target);
                    if (client.player.distanceToSqr(entity) > detectionRangeSq) continue;

                    // Detection/labels may use the full ESP range, but long-distance
                    // lines are deliberately capped to prevent screen-filling beams.
                    if (distanceSq <= tracerRangeSq) {
                        Gizmos.line(cameraPos, target, SpellConfig.entityEspColor, SpellConfig.entityLineWidth).setAlwaysOnTop();
                    }

                    double distance = Math.sqrt(client.player.distanceToSqr(entity));
                    if (SpellConfig.entityShowNames) {
                        Gizmos.billboardTextOverMob(entity, 0, entity.getName().getString(),
                                SpellConfig.entityEspColor, 0.025f).setAlwaysOnTop();
                    }
                    if (SpellConfig.entityShowDistance) {
                        Gizmos.billboardTextOverMob(entity, 1, String.format("%.1fm", distance),
                                0xFFFFFFFF, 0.02f).setAlwaysOnTop();
                    }
                }
            }
        });
    }

    public static void tick(Minecraft client) {
        if (!SpellConfig.espEnabled || client.level == null || client.player == null) {
            VISIBLE.clear();
            OUTLINE_EDGES.clear();
            return;
        }
        if (++ticks % 5 != 0) return;

        ClientLevel level = client.level;
        BlockPos origin = client.player.blockPosition();
        int range = Math.min(SpellConfig.espRange, 32);
        int vertical = Math.min(range, 16);
        List<BlockPos> found = new ArrayList<>();

        for (int x = origin.getX() - range; x <= origin.getX() + range; x++) {
            for (int y = Math.max(level.getMinY(), origin.getY() - vertical);
                 y <= Math.min(level.getMaxY(), origin.getY() + vertical); y++) {
                for (int z = origin.getZ() - range; z <= origin.getZ() + range; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                    if (SpellConfig.espBlocks.contains(id)) found.add(pos);
                }
            }
        }
        VISIBLE.clear();
        VISIBLE.addAll(found);
        OUTLINE_EDGES.clear();
        OUTLINE_EDGES.addAll(buildMergedOutline(found));
    }
}

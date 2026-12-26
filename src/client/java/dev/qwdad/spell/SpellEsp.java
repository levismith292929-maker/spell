package dev.qwdad.spell;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SpellEsp {
    private static final List<BlockPos> VISIBLE = new ArrayList<>();
    private static final List<Edge> OUTLINE_EDGES = new ArrayList<>();
    private static int ticks;

    private record Edge(int lineAxis, int planeAxis, int plane, int fixed, int start) {
        Vec3 from() { return point(start, fixed, plane); }
        Vec3 to() { return point(start + 1, fixed, plane); }
        private Vec3 point(int along, int fixedValue, int planeValue) {
            double[] p = new double[3];
            p[lineAxis] = along;
            p[3 - lineAxis - planeAxis] = fixedValue;
            p[planeAxis] = planeValue;
            return new Vec3(p[0], p[1], p[2]);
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

    private static List<Edge> buildMergedOutline(List<BlockPos> blocks) {
        Set<BlockPos> selected = new HashSet<>(blocks);
        Set<Edge> edges = new HashSet<>();
        int[][] directions = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0},
                {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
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
        return new ArrayList<>(edges);
    }

    private SpellEsp() {}

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Minecraft client = Minecraft.getInstance();
            if (SpellConfig.espEnabled && client.player != null) {
                boolean outline = SpellConfig.blockEspMode.equals("OUTLINE") || SpellConfig.blockEspMode.equals("BOTH");
                boolean tracer = SpellConfig.blockEspMode.equals("TRACER") || SpellConfig.blockEspMode.equals("BOTH");
                GizmoStyle style = GizmoStyle.stroke(SpellConfig.espColor, SpellConfig.blockLineWidth);
                Vec3 eye = client.player.getEyePosition();
                if (outline) {
                    for (Edge edge : OUTLINE_EDGES) {
                        Gizmos.line(edge.from(), edge.to(), SpellConfig.espColor, SpellConfig.blockLineWidth).setAlwaysOnTop();
                    }
                }
                for (BlockPos pos : VISIBLE) {
                    if (tracer) {
                        Vec3 target = Vec3.atCenterOf(pos);
                        Gizmos.line(eye, target, SpellConfig.espColor, SpellConfig.blockLineWidth).setAlwaysOnTop();
                    }
                }
            }
            if (SpellConfig.entityEspEnabled && client.level != null && client.player != null) {
                Vec3 start = client.player.getEyePosition();
                double maxDistanceSq = (double) SpellConfig.entityEspRange * SpellConfig.entityEspRange;
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (entity == client.player || entity.isRemoved() || entity.isSpectator()) continue;
                    String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
                    if (!SpellConfig.espEntities.contains(id)) continue;
                    if (client.player.distanceToSqr(entity) > maxDistanceSq) continue;
                    Vec3 end = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
                    Gizmos.line(start, end, SpellConfig.entityEspColor, SpellConfig.entityLineWidth).setAlwaysOnTop();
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

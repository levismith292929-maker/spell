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
import java.util.List;

public final class SpellEsp {
    private static final List<BlockPos> VISIBLE = new ArrayList<>();
    private static int ticks;

    private SpellEsp() {}

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Minecraft client = Minecraft.getInstance();
            if (SpellConfig.espEnabled && client.player != null) {
                boolean outline = SpellConfig.blockEspMode.equals("OUTLINE") || SpellConfig.blockEspMode.equals("BOTH");
                boolean tracer = SpellConfig.blockEspMode.equals("TRACER") || SpellConfig.blockEspMode.equals("BOTH");
                GizmoStyle style = GizmoStyle.stroke(SpellConfig.espColor, SpellConfig.blockLineWidth);
                Vec3 eye = client.player.getEyePosition();
                for (BlockPos pos : VISIBLE) {
                    if (outline) Gizmos.cuboid(pos, style).setAlwaysOnTop();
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
    }
}

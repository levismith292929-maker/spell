package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.render.AltModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fabric API routes terrain tessellation through AltModelBlockRenderer and a
 * QuadEmitter. Transform each hidden terrain block's emitted quads at that
 * boundary so both their render layer and alpha are changed before buffering.
 */
@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionCompiler")
public abstract class SectionCompilerXrayMixin {
    @Redirect(
            method = "compile",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/fabric/api/client/renderer/v1/render/AltModelBlockRenderer;tesselateBlock(Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadEmitter;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"
            )
    )
    private void spell$translucentTerrainBlocks(
            AltModelBlockRenderer renderer,
            QuadEmitter output,
            float x, float y, float z,
            net.minecraft.client.renderer.block.BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            net.minecraft.client.renderer.block.dispatch.BlockStateModel model,
            long seed
    ) {
        if (!SpellConfig.xrayEnabled) {
            renderer.tesselateBlock(output, x, y, z, level, pos, state, model, seed);
            return;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (SpellConfig.visibleBlocks.contains(blockId)) {
            renderer.tesselateBlock(output, x, y, z, level, pos, state, model, seed);
            return;
        }

        float opacity = Math.max(0.0f, Math.min(1.0f, SpellConfig.hiddenOpacity));
        output.pushTransform(quad -> {
            quad.chunkLayer(ChunkSectionLayer.TRANSLUCENT);
            for (int vertex = 0; vertex < 4; vertex++) {
                int color = quad.color(vertex);
                int alpha = (color >>> 24) & 0xFF;
                int adjustedAlpha = Math.round(alpha * opacity);
                quad.color(vertex, (color & 0x00FFFFFF) | (adjustedAlpha << 24));
            }
            return true;
        });
        try {
            renderer.tesselateBlock(output, x, y, z, level, pos, state, model, seed);
        } finally {
            output.popTransform();
        }
    }
}

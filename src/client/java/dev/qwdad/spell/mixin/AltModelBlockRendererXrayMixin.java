package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the X-Ray layer/alpha transform inside Fabric Indigo's actual block
 * tessellator. Fabric API redirects SectionCompiler's vanilla call before it
 * reaches Indigo, so targeting SectionCompiler's AltModelBlockRenderer call
 * directly is incorrect. The emitter's normal Indigo transform is pushed
 * first; this transform is stacked above it and removed before Indigo pops
 * its own transform.
 */
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl")
public abstract class AltModelBlockRendererXrayMixin {
    @Inject(
            method = "tesselateBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadEmitter;pushTransform(Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadTransform;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void spell$pushXrayTransform(
            QuadEmitter output,
            float x, float y, float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState blockState,
            BlockStateModel model,
            long seed,
            CallbackInfo ci
    ) {
        if (!spell$shouldTranslucent(blockState)) return;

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
    }

    @Inject(
            method = "tesselateBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadEmitter;popTransform()V"
            )
    )
    private void spell$popXrayTransform(
            QuadEmitter output,
            float x, float y, float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState blockState,
            BlockStateModel model,
            long seed,
            CallbackInfo ci
    ) {
        if (spell$shouldTranslucent(blockState)) {
            output.popTransform();
        }
    }

    private static boolean spell$shouldTranslucent(BlockState state) {
        if (!SpellConfig.xrayEnabled) return false;
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return !SpellConfig.visibleBlocks.contains(blockId);
    }
}

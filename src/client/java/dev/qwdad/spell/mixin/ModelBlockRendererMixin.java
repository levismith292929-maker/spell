package dev.qwdad.spell.mixin;

import com.mojang.blaze3d.vertex.QuadInstance;
import dev.qwdad.spell.SpellConfig;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {
    private static final ThreadLocal<Float> SPELL_XRAY_OPACITY = ThreadLocal.withInitial(() -> -1.0f);

    @Inject(method = "tesselateBlock", at = @At("HEAD"))
    private void spell$beginXray(BlockQuadOutput output, float x, float y, float z,
                                 BlockAndTintGetter level, BlockPos pos, BlockState state,
                                 BlockStateModel model, long seed, CallbackInfo ci) {
        String className = level.getClass().getName();
        boolean terrainMesh = className.contains("RenderRegion") || className.contains("ChunkRender");
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (SpellConfig.xrayEnabled && terrainMesh && !SpellConfig.visibleBlocks.contains(id)) {
            SPELL_XRAY_OPACITY.set(SpellConfig.hiddenOpacity);
        } else {
            SPELL_XRAY_OPACITY.set(-1.0f);
        }
    }

    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true)
    private BlockQuadOutput spell$useTranslucentOutput(BlockQuadOutput original) {
        float opacity = SPELL_XRAY_OPACITY.get();
        if (opacity < 0.0f) return original;
        return (x, y, z, quad, instance) -> {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            BakedQuad translucentQuad = new BakedQuad(
                    quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                    quad.direction(),
                    new BakedQuad.MaterialInfo(info.sprite(), ChunkSectionLayer.TRANSLUCENT,
                            info.itemRenderType(), info.tintIndex(), info.shade(), info.lightEmission())
            );
            QuadInstance translucentInstance = new QuadInstance();
            for (int vertex = 0; vertex < 4; vertex++) {
                int color = instance.getColor(vertex);
                int alpha = (color >>> 24) & 0xFF;
                int adjustedAlpha = Math.round(alpha * opacity);
                translucentInstance.setColor(vertex, (color & 0x00FFFFFF) | (adjustedAlpha << 24));
                translucentInstance.setLightCoords(vertex, instance.getLightCoords(vertex));
            }
            translucentInstance.setOverlayCoords(instance.overlayCoords());
            original.put(x, y, z, translucentQuad, translucentInstance);
        };
    }

    @Inject(method = "tesselateBlock", at = @At("RETURN"))
    private void spell$endXray(BlockQuadOutput output, float x, float y, float z,
                               BlockAndTintGetter level, BlockPos pos, BlockState state,
                               BlockStateModel model, long seed, CallbackInfo ci) {
        SPELL_XRAY_OPACITY.remove();
    }

    @Inject(method = "shouldRenderFace", at = @At("RETURN"), cancellable = true)
    private void spell$showVisibleBlockFace(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                             Direction direction, BlockPos neighborPos,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (!SpellConfig.xrayEnabled) return;
        String currentId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!SpellConfig.visibleBlocks.contains(currentId)) return;
        BlockState neighbor = level.getBlockState(neighborPos);
        String neighborId = BuiltInRegistries.BLOCK.getKey(neighbor.getBlock()).toString();
        if (!SpellConfig.visibleBlocks.contains(neighborId)) cir.setReturnValue(true);
    }
}

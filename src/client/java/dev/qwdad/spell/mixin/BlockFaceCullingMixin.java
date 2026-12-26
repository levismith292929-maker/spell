package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class BlockFaceCullingMixin {
    @Inject(method = "shouldRenderFace", at = @At("RETURN"), cancellable = true)
    private static void spell$keepSelectedBlockFaces(BlockState state, BlockState neighborState,
                                                       Direction direction,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (!SpellConfig.xrayEnabled) return;
        String currentId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String neighborId = BuiltInRegistries.BLOCK.getKey(neighborState.getBlock()).toString();
        boolean currentVisible = SpellConfig.visibleBlocks.contains(currentId);
        boolean neighborVisible = SpellConfig.visibleBlocks.contains(neighborId);

        if (currentVisible && !neighborVisible) {
            cir.setReturnValue(true);
        } else if (!currentVisible && neighborVisible) {
            cir.setReturnValue(false);
        } else if (!currentVisible && !neighborVisible
                && Block.isFaceFull(state.getOcclusionShape(), direction)
                && Block.isFaceFull(neighborState.getOcclusionShape(), direction.getOpposite())) {
            cir.setReturnValue(false);
        }
    }
}

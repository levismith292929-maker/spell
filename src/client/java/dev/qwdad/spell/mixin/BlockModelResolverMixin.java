package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(targets = "net.minecraft.client.renderer.block.BlockModelResolver")
public abstract class BlockModelResolverMixin {
    @Inject(method = "update", at = @At("RETURN"))
    private void spell$filterUnselectedBlocks(BlockModelRenderState renderState, BlockState state,
                                               @Coerce Object displayContext, CallbackInfo ci) {
        if (!SpellConfig.xrayEnabled) return;
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!SpellConfig.visibleBlocks.contains(id)) renderState.clear();
    }
}

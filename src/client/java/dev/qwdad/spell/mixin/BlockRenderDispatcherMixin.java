package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(BlockRenderDispatcher.class)
public abstract class BlockRenderDispatcherMixin {
    @Inject(method = "renderBatched", at = @At("HEAD"), cancellable = true)
    private void spell$hideUnselectedBlocks(BlockState state, BlockPos pos, BlockAndTintGetter level,
                                            PoseStack poseStack, VertexConsumer consumer, boolean cull,
                                            List<?> parts, CallbackInfo ci) {
        if (!SpellConfig.xrayEnabled) return;
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!SpellConfig.visibleBlocks.contains(id)) ci.cancel();
    }
}

package dev.qwdad.spell.mixin;

import dev.qwdad.spell.SpellConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase")
public abstract class BlockStateSolidRenderMixin {
    @Inject(method = "isSolidRender", at = @At("RETURN"), cancellable = true)
    private void spell$doNotOccludeTerrainInXray(CallbackInfoReturnable<Boolean> cir) {
        if (!SpellConfig.xrayEnabled) return;
        BlockState state = (BlockState) (Object) this;
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!SpellConfig.visibleBlocks.contains(id)) cir.setReturnValue(false);
    }
}

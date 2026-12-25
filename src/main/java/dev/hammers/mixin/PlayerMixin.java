package dev.hammers.mixin;

import dev.hammers.Hammers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void hammers$slower(BlockState state, CallbackInfoReturnable<Float> cir) {
        if (Hammers.isHammer(((Player) (Object) this).getMainHandItem())) {
            cir.setReturnValue(cir.getReturnValueF() * 0.8f);
        }
    }
}

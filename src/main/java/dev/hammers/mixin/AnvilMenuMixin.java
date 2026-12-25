package dev.hammers.mixin;

import dev.hammers.Hammers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
    @Shadow @Final private DataSlot cost;

    private boolean hammers$free() {
        return Hammers.hasIronHammer(((ItemCombinerMenuAccessor) this).hammers$player());
    }

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40))
    private int hammers$limit(int limit) {
        return hammers$free() ? Integer.MAX_VALUE : limit;
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void hammers$noCost(CallbackInfo ci) {
        if (hammers$free()) cost.set(0);
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void hammers$take(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> cir) {
        if (hammers$free()) cir.setReturnValue(hasItem);
    }
}

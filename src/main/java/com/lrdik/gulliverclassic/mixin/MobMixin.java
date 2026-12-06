package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.mount.MountController;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "getControllingPassenger", at = @At("RETURN"), cancellable = true)
    private void gulliverclassic$allowTinyRiderSteering(CallbackInfoReturnable<LivingEntity> cir) {
        if (cir.getReturnValue() != null) {
            return;
        }

        Mob self = (Mob) (Object) this;
        if (self.isNoAi()) {
            return;
        }

        Entity firstPassenger = self.getFirstPassenger();
        if (firstPassenger instanceof Player player && MountController.canSteerMount(self, player)) {
            cir.setReturnValue(player);
        }
    }
}

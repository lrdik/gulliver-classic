package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.mount.MountController;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityRiddenMixin {
    @Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
    private void gulliverclassic$getRiddenInput(Player player, Vec3 travelVector, CallbackInfoReturnable<Vec3> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (MountController.canSteerMount(self, player)) {
            cir.setReturnValue(MountController.getRiddenInput(self, player));
        }
    }

    @Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
    private void gulliverclassic$getRiddenSpeed(Player player, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (MountController.canSteerMount(self, player)) {
            cir.setReturnValue(MountController.getRiddenSpeed(self, player));
        }
    }

    @Inject(method = "tickRidden", at = @At("TAIL"))
    private void gulliverclassic$tickRidden(Player player, Vec3 travelVector, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (MountController.canSteerMount(self, player)) {
            MountController.tickRidden(self, player, travelVector);
        }
    }
}

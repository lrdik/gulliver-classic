package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.event.GulliverEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts LivingEntity.travel() when a tiny player is wall-climbing with a Slimeball or on a Honey Block,
 * so vanilla's camera-rotated moveRelative() and gravity never interfere with pure W/A/D/S/Shift wall movement.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected boolean jumping;

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void gulliverclassic$wallClimbTravel(Vec3 travelVector, CallbackInfo ci) {
        if ((Object) this instanceof Player player) {
            if (GulliverEvents.tryPerformWallClimbTravel(player, travelVector, this.jumping)) {
                ci.cancel();
            }
        }
    }
}

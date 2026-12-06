package com.lrdik.gulliverclassic.mixin;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private BlockGetter level;

    @Shadow
    private Entity entity;

    @Shadow
    private Vec3 position;

    @Shadow
    @Final
    private Vector3f forwards;

    /**
     * Vanilla offsets third-person camera raycasts by +-0.1 blocks around the eye position.
     * When a tiny player (e.g. 0.125x, half-width 0.0375) climbs a wall with a slimeball,
     * +-0.1 starts INSIDE the wall block and collapses F5 zoom to 0.0 right against the player.
     */
    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void gulliverclassic$scaleCameraRaycastMargin(float maxZoom, CallbackInfoReturnable<Float> cir) {
        if (!(this.entity instanceof LivingEntity living)) {
            return;
        }

        float scale = living.getScale();
        if (scale >= 1.0F) {
            return;
        }

        float margin = Math.max(0.004F, 0.025F * scale);
        float resultZoom = maxZoom;

        for (int i = 0; i < 8; i++) {
            float dx = ((i & 1) * 2 - 1) * margin;
            float dy = ((i >> 1 & 1) * 2 - 1) * margin;
            float dz = ((i >> 2 & 1) * 2 - 1) * margin;
            Vec3 start = this.position.add(dx, dy, dz);
            Vec3 end = start.add(new Vec3(this.forwards).scale(-maxZoom));
            HitResult hit = this.level.clip(new ClipContext(
                    start,
                    end,
                    ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE,
                    this.entity
            ));
            if (hit.getType() != HitResult.Type.MISS) {
                float distSqr = (float) hit.getLocation().distanceToSqr(this.position);
                if (distSqr < Mth.square(resultZoom)) {
                    resultZoom = Mth.sqrt(distSqr);
                }
            }
        }

        cir.setReturnValue(resultZoom);
    }
}

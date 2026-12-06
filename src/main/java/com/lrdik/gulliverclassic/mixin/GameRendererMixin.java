package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    /**
     * Scales down the camera near-clipping plane when the player is tiny.
     * Vanilla hardcodes 0.05F, which exceeds a tiny player's hitbox half-width (e.g. 0.0375 at 0.125x)
     * and causes X-ray clipping through walls when pressing against blocks.
     */
    @ModifyArg(
            method = "getProjectionMatrix",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"
            ),
            index = 2
    )
    private float gulliverclassic$scaleNearClipPlane(float originalNear) {
        Entity cameraEntity = this.minecraft.getCameraEntity();
        if (cameraEntity instanceof LivingEntity living) {
            double scale = SizeManager.getCurrentScale(living);
            if (scale < 1.0D) {
                return (float) Math.max(0.004D, originalNear * scale);
            }
        }
        return originalNear;
    }
}

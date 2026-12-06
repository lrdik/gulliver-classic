package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.client.GulliverPlayerLayer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(
            method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At("TAIL")
    )
    private void gulliverclassic$animateTinyActions(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }

        if (GulliverPlayerLayer.isHoldingPaperOverhead(player)) {
            // Classic Gulliver pose: both arms raised overhead holding the paper sheet
            float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 0.08F : 0.0F;
            this.rightArm.xRot = (float) -Math.PI + 0.12F;
            this.leftArm.xRot = (float) -Math.PI + 0.12F;
            this.rightArm.zRot = -0.18F + sway;
            this.leftArm.zRot = 0.18F + sway;
            this.rightArm.yRot = 0.0F;
            this.leftArm.yRot = 0.0F;
        } else if (GulliverPlayerLayer.isClimbingWithSlime(player)) {
            // Wall-climbing arm animation while holding a slimeball
            float climbWave = Mth.sin(ageInTicks * 0.45F) * 0.55F;
            this.rightArm.xRot = -1.75F + climbWave;
            this.leftArm.xRot = -1.75F - climbWave;
            this.rightArm.zRot = 0.12F;
            this.leftArm.zRot = -0.12F;
        }
    }
}

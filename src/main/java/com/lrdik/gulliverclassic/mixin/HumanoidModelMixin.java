package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.client.GulliverPlayerLayer;
import com.lrdik.gulliverclassic.mount.MountController;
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

    @Shadow
    @Final
    public ModelPart rightLeg;

    @Shadow
    @Final
    public ModelPart leftLeg;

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
            // Stretch both arms ~2.5 pixels higher so the overhead paper clears the head/hat cleanly
            float stretchedY = player.isCrouching() ? 2.7F : -0.5F;
            float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 0.06F : 0.0F;
            this.rightArm.y = stretchedY;
            this.leftArm.y = stretchedY;
            this.rightArm.xRot = (float) -Math.PI + 0.08F;
            this.leftArm.xRot = (float) -Math.PI + 0.08F;
            this.rightArm.zRot = -0.14F + sway;
            this.leftArm.zRot = 0.14F + sway;
            this.rightArm.yRot = 0.0F;
            this.leftArm.yRot = 0.0F;
        } else if (GulliverPlayerLayer.isClimbingWithSlime(player)) {
            // World-Y-driven climbing strokes so arms match actual movement on the block and freeze when stopped
            double scale = Math.max(0.0625D, player.getScale());
            float phase = (float) (player.getY() / (0.62D * scale)) * Mth.TWO_PI;
            float climbWave = Mth.sin(phase) * 0.58F;
            this.rightArm.xRot = -1.85F + climbWave;
            this.leftArm.xRot = -1.85F - climbWave;
            this.rightArm.zRot = 0.12F;
            this.leftArm.zRot = -0.12F;
            this.rightArm.yRot = 0.0F;
            this.leftArm.yRot = 0.0F;
        } else if (player.getVehicle() instanceof LivingEntity mount && MountController.canSteerMount(mount, player)) {
            // Holding reins pose when steering a mount
            this.rightArm.xRot = -0.95F;
            this.leftArm.xRot = -0.95F;
            this.rightArm.yRot = -0.15F;
            this.leftArm.yRot = 0.15F;
        }

        if (GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            // Surf/raft balancing stance instead of walking leg swing on water
            float wave = Mth.sin(ageInTicks * 0.16F) * 0.05F;
            this.rightLeg.xRot = 0.06F;
            this.leftLeg.xRot = -0.06F;
            this.rightLeg.zRot = 0.07F;
            this.leftLeg.zRot = -0.07F;

            if (!GulliverPlayerLayer.isHoldingPaperOverhead(player) && !GulliverPlayerLayer.isClimbingWithSlime(player)) {
                this.rightArm.xRot = this.rightArm.xRot * 0.25F;
                this.leftArm.xRot = this.leftArm.xRot * 0.25F;
                this.rightArm.zRot = 0.24F + wave;
                this.leftArm.zRot = -0.24F - wave;
            }
        }
    }
}

package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.client.GulliverPlayerLayer;
import com.lrdik.gulliverclassic.event.GulliverEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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

        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);

        if (GulliverPlayerLayer.isHoldingPaperOverhead(player)) {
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
            // Frame-interpolated (144Hz smooth!) vertical + lateral wall-climbing animation
            double px = Mth.lerp(pt, player.xo, player.getX());
            double py = Mth.lerp(pt, player.yo, player.getY());
            double pz = Mth.lerp(pt, player.zo, player.getZ());

            Vec3 wallNormal = GulliverEvents.findClimbedWallNormal(player);
            double lateral = 0.0D;
            if (wallNormal != null) {
                // Horizontal tangent vector along the wall face (-normal.z, 0, normal.x)
                lateral = px * (-wallNormal.z) + pz * wallNormal.x;
            }

            // Calm 0.48-block cycle driven by both vertical climb AND left/right crawling
            float verticalPhase = (float) ((py + lateral * 0.65D) / 0.48D) * Mth.TWO_PI;
            float lateralPhase = (float) (lateral / 0.36D) * Mth.TWO_PI;

            float climbWave = Mth.sin(verticalPhase) * 0.50F;
            float sideWave = Mth.sin(lateralPhase) * 0.28F;

            this.rightArm.xRot = -1.85F + climbWave;
            this.leftArm.xRot = -1.85F - climbWave;
            this.rightArm.zRot = 0.14F + sideWave;
            this.leftArm.zRot = -0.14F + sideWave;
            this.rightArm.yRot = -sideWave * 0.5F;
            this.leftArm.yRot = -sideWave * 0.5F;

            // Subtle climbing leg movement too!
            this.rightLeg.xRot = -0.25F - climbWave * 0.55F;
            this.leftLeg.xRot = -0.25F + climbWave * 0.55F;
            this.rightLeg.zRot = 0.08F + sideWave * 0.4F;
            this.leftLeg.zRot = -0.08F + sideWave * 0.4F;
        }

        if (GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            float paddleAmount = (float) Mth.clamp(Math.hypot(dx, dz) * 20.0D, 0.0D, 1.0D);
            float wave = Mth.sin(ageInTicks * 0.16F) * 0.05F;

            // Surf/raft balancing leg stance (deeper crouch brace when submerging on Shift)
            float kneeBrace = player.isShiftKeyDown() ? 0.18F : 0.06F;
            this.rightLeg.xRot = kneeBrace + wave * 0.4F;
            this.leftLeg.xRot = -kneeBrace - wave * 0.4F;
            this.rightLeg.zRot = 0.08F;
            this.leftLeg.zRot = -0.08F;

            if (!GulliverPlayerLayer.isHoldingPaperOverhead(player) && !GulliverPlayerLayer.isClimbingWithSlime(player)) {
                if (player.isShiftKeyDown()) {
                    // Pushing down to submerge the lily pad
                    this.rightArm.xRot = -0.55F;
                    this.leftArm.xRot = -0.55F;
                    this.rightArm.zRot = 0.30F;
                    this.leftArm.zRot = -0.30F;
                } else {
                    // Smooth rowing / water-paddling stroke when drifting across water + idle wave balance
                    float paddleCycle = ageInTicks * 0.24F;
                    float rowForward = Mth.sin(paddleCycle) * 0.55F * paddleAmount;
                    float rowSweep = Mth.cos(paddleCycle) * 0.25F * paddleAmount;

                    this.rightArm.xRot = -0.30F * paddleAmount + rowForward;
                    this.leftArm.xRot = -0.30F * paddleAmount + rowForward;
                    this.rightArm.zRot = 0.26F + wave + Math.max(0.0F, rowSweep);
                    this.leftArm.zRot = -0.26F - wave - Math.max(0.0F, rowSweep);
                }
            }
        }
    }
}

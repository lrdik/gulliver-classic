package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.GulliverClassic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = GulliverClassic.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class GulliverClientGameEvents {
    private GulliverClientGameEvents() {
    }

    /**
     * Keeps third-person camera at a comfortable viewing distance when tiny.
     */
    @SubscribeEvent
    public static void onCalculateDetachedCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        float scale = event.getEntityScalingFactor();
        if (scale > 0.0F && scale < 1.0F) {
            float boostedPreScaleDistance = event.getDistance() / (float) Math.pow(scale, 0.38D);
            event.setDistance(boostedPreScaleDistance);
        }
    }

    /**
     * Renders custom two-handed first-person animations for:
     * 1) Holding the Paper parachute overhead with both raised arms.
     * 2) Alternating hand-over-hand wall climbing with Slimeballs in both hands.
     * 3) Hiding the waist-level Lily Pad while standing on the Lily Pad raft.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        if (GulliverPlayerLayer.isHoldingPaperOverhead(player)) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
                renderFirstPersonPaperOverhead(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        player,
                        event.getPartialTick(),
                        event.getInterpolatedPitch()
                );
            }
            return;
        }

        if (GulliverPlayerLayer.isClimbingWithSlime(player)) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
                renderFirstPersonSlimeClimb(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        player,
                        event.getPartialTick()
                );
            }
            return;
        }

        if (event.getItemStack().is(Items.LILY_PAD) && GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            event.setCanceled(true);
        }
    }

    private static void renderFirstPersonPaperOverhead(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float partialTick,
            float pitch
    ) {
        float ageInTicks = player.tickCount + partialTick;
        float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 3.5F : 0.0F;
        // Looking up (pitch < 0) brings the overhead canopy & hands further down into center view
        float pitchShiftY = Mth.clamp(-pitch / 90.0F, -0.25F, 0.55F) * 0.34F;

        poseStack.pushPose();
        poseStack.translate(0.0F, -pitchShiftY, 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway));

        // Right arm reaching up to grip the right side of the paper
        poseStack.pushPose();
        poseStack.translate(0.36F, -0.14F, -0.56F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(12.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        renderCleanArm(poseStack, buffer, packedLight, player, true);
        poseStack.popPose();

        // Left arm reaching up to grip the left side of the paper
        poseStack.pushPose();
        poseStack.translate(-0.36F, -0.14F, -0.56F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-12.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        renderCleanArm(poseStack, buffer, packedLight, player, false);
        poseStack.popPose();

        // Overhead paper sheet resting directly across both raised fists
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.44F, -0.75F);
        poseStack.mulPose(Axis.XP.rotationDegrees(78.0F));
        poseStack.scale(1.18F, 1.18F, 1.18F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player,
                GulliverPlayerLayer.PAPER_STACK,
                ItemDisplayContext.FIXED,
                false,
                poseStack,
                buffer,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        poseStack.popPose();

        poseStack.popPose();
    }

    private static void renderFirstPersonSlimeClimb(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float partialTick
    ) {
        float ageInTicks = player.tickCount + partialTick;
        boolean paused = player.isShiftKeyDown();
        float phase = ageInTicks * 0.58F;
        float rightY = paused ? 0.04F : Mth.sin(phase) * 0.16F;
        float leftY = paused ? -0.04F : -Mth.sin(phase) * 0.16F;
        float rightZ = paused ? 0.0F : -Math.max(0.0F, Mth.cos(phase)) * 0.06F;
        float leftZ = paused ? 0.0F : -Math.max(0.0F, -Mth.cos(phase)) * 0.06F;

        renderClimbingHandWithSlime(poseStack, buffer, packedLight, player, true, 0.32F, -0.44F + rightY, -0.54F + rightZ);
        renderClimbingHandWithSlime(poseStack, buffer, packedLight, player, false, -0.32F, -0.44F + leftY, -0.54F + leftZ);
    }

    private static void renderClimbingHandWithSlime(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            boolean rightHand,
            float x,
            float y,
            float z
    ) {
        float side = rightHand ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 10.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-36.0F));

        // Arm (rotated 180 around Y so inner palm faces forward toward the wall)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        renderCleanArm(poseStack, buffer, packedLight, player, rightHand);
        poseStack.popPose();

        // Slimeball pressed in the palm at the tip of the hand (Y = +0.58)
        poseStack.pushPose();
        poseStack.translate(-side * 0.04F, 0.58F, -0.08F);
        poseStack.scale(0.32F, 0.32F, 0.32F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player,
                GulliverPlayerLayer.SLIME_BALL_STACK,
                ItemDisplayContext.FIXED,
                false,
                poseStack,
                buffer,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        poseStack.popPose();

        poseStack.popPose();
    }

    /**
     * Renders a single player arm + sleeve centered cleanly at shoulder (0, 0, 0)
     * extending to the fist at (0, +0.625, 0) without mutating third-person model state.
     */
    private static void renderCleanArm(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            boolean right
    ) {
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        PlayerModel<AbstractClientPlayer> model = playerRenderer.getModel();
        ModelPart arm = right ? model.rightArm : model.leftArm;
        ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;

        float origX = arm.x, origY = arm.y, origZ = arm.z;
        float origXRot = arm.xRot, origYRot = arm.yRot, origZRot = arm.zRot;
        boolean origArmVis = arm.visible, origSleeveVis = sleeve.visible;

        arm.x = 0.0F;
        arm.y = 0.0F;
        arm.z = 0.0F;
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
        arm.visible = true;

        sleeve.copyFrom(arm);
        sleeve.visible = true;

        ResourceLocation skin = player.getSkin().texture();
        arm.render(poseStack, buffer.getBuffer(RenderType.entitySolid(skin)), packedLight, OverlayTexture.NO_OVERLAY);
        sleeve.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(skin)), packedLight, OverlayTexture.NO_OVERLAY);

        arm.x = origX;
        arm.y = origY;
        arm.z = origZ;
        arm.xRot = origXRot;
        arm.yRot = origYRot;
        arm.zRot = origZRot;
        arm.visible = origArmVis;
        sleeve.copyFrom(arm);
        sleeve.visible = origSleeveVis;
    }

    /**
     * Renders the Lily Pad raft beneath the player's feet in first-person view when looking down.
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        if (camera.isDetached()) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || player.isInvisible()) {
            return;
        }

        if (!GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            return;
        }

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        Vec3 camPos = camera.getPosition();

        float scale = player.getScale();
        float ageInTicks = player.tickCount + pt;
        int light = LevelRenderer.getLightColor(player.level(), player.blockPosition());

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float waveRoll = Mth.sin(ageInTicks * 0.16F) * 2.5F;
        float wavePitch = Mth.cos(ageInTicks * 0.13F) * 2.0F;
        double raftY = py + 0.05D * scale;

        poseStack.translate(px - camPos.x, raftY - camPos.y, pz - camPos.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(waveRoll));
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F + wavePitch));
        float raftScale = 2.15F * scale;
        poseStack.scale(raftScale, raftScale, raftScale);

        mc.getItemRenderer().renderStatic(
                player,
                GulliverPlayerLayer.LILY_PAD_STACK,
                ItemDisplayContext.FIXED,
                false,
                poseStack,
                bufferSource,
                player.level(),
                light,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        poseStack.popPose();

        bufferSource.endBatch();
    }
}

package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.GulliverClassic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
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
     * Keeps third-person camera at a comfortable viewing distance when tiny instead of
     * scaling linearly all the way down to 0.5 blocks.
     */
    @SubscribeEvent
    public static void onCalculateDetachedCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        float scale = event.getEntityScalingFactor();
        if (scale > 0.0F && scale < 1.0F) {
            // Final distance before raycast = distance * scale -> 4.0 * scale^0.62 (~1.1 blocks at 0.125x)
            float boostedPreScaleDistance = event.getDistance() / (float) Math.pow(scale, 0.38D);
            event.setDistance(boostedPreScaleDistance);
        }
    }

    /**
     * Hides the waist-level first-person item when Paper is held overhead or Lily Pad is underfoot.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        if (event.getItemStack().is(Items.PAPER) && GulliverPlayerLayer.isHoldingPaperOverhead(player)) {
            event.setCanceled(true);
        } else if (event.getItemStack().is(Items.LILY_PAD) && GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            event.setCanceled(true);
        }
    }

    /**
     * Renders the Paper parachute above the player's head and the Lily Pad raft beneath the player's feet
     * in first-person view (where PlayerRenderer layers do not run).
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

        boolean showPaper = GulliverPlayerLayer.isHoldingPaperOverhead(player);
        boolean showRaft = GulliverPlayerLayer.isOnLilyPadRaft(player);
        if (!showPaper && !showRaft) {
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
        var itemRenderer = mc.getItemRenderer();

        if (showPaper) {
            poseStack.pushPose();
            float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 4.5F : 0.0F;
            float yaw = Mth.lerp(pt, player.yRotO, player.getYRot());
            double paperY = py + player.getEyeHeight() + 0.26D * scale;

            poseStack.translate(px - camPos.x, paperY - camPos.y, pz - camPos.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            float paperScale = 1.55F * scale;
            poseStack.scale(paperScale, paperScale, paperScale);

            itemRenderer.renderStatic(
                    player,
                    GulliverPlayerLayer.PAPER_STACK,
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
        }

        if (showRaft) {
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

            itemRenderer.renderStatic(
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
        }

        bufferSource.endBatch();
    }
}

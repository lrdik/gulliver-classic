package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.mount.MountController;
import com.lrdik.gulliverclassic.size.SizeManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = GulliverClassic.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class GulliverClientGameEvents {
    private static final ResourceLocation WING_EMPTY = GulliverClassic.id("textures/gui/wing_empty.png");
    private static final ResourceLocation WING_FULL = GulliverClassic.id("textures/gui/wing_full.png");
    private static final ResourceLocation WING_HALF = GulliverClassic.id("textures/gui/wing_half.png");
    private static final ResourceLocation WING_EXHAUSTED = GulliverClassic.id("textures/gui/wing_exhausted.png");
    private static final ResourceLocation WING_EXHAUSTED_HALF = GulliverClassic.id("textures/gui/wing_exhausted_half.png");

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
     * Renders body/world-anchored two-handed first-person animations for:
     * 1) Holding the large Paper parachute overhead (fixed to body while head turns freely).
     * 2) World-Y-anchored Slimeball wall climbing (hands stick to points on the block face).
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
                        event.getPartialTick(),
                        event.getInterpolatedPitch()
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
        float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 3.0F : 0.0F;
        float viewYaw = player.getViewYRot(partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float yawDiff = Mth.wrapDegrees(viewYaw - bodyYaw);

        poseStack.pushPose();
        // Counter-rotate camera pitch & head yaw so arms stay anchored to the body overhead
        // while only the player's head moves up/down/around!
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch * 0.94F));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDiff * 0.85F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway));

        // Right arm: closer to center & slimmer so it matches the large overhead paper canopy
        poseStack.pushPose();
        poseStack.translate(0.18F, -0.10F, -0.36F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(9.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.62F, 0.72F, 0.62F);
        renderCleanArm(poseStack, buffer, packedLight, player, true);
        poseStack.popPose();

        // Left arm: closer to center & slimmer
        poseStack.pushPose();
        poseStack.translate(-0.18F, -0.10F, -0.36F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-9.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.62F, 0.72F, 0.62F);
        renderCleanArm(poseStack, buffer, packedLight, player, false);
        poseStack.popPose();

        // Large overhead paper sheet (~2.6x scale) resting directly on both raised hands
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.34F, -0.48F);
        poseStack.mulPose(Axis.XP.rotationDegrees(86.0F));
        poseStack.scale(2.60F, 2.60F, 2.60F);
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
            float partialTick,
            float pitch
    ) {
        double py = Mth.lerp(partialTick, player.yo, player.getY());
        double scale = Math.max(0.0625D, player.getScale());
        float viewYaw = player.getViewYRot(partialTick);
        float wallYaw = findClimbedWallYaw(player, partialTick);
        float yawDiff = Mth.wrapDegrees(viewYaw - wallYaw);

        // Full 2-hand climb cycle driven strictly by actual world Y coordinate!
        double worldCycle = 0.62D * scale;
        float tRight = Mth.positiveModulo((float) (py / worldCycle), 1.0F);
        float tLeft = Mth.positiveModulo(tRight + 0.5F, 1.0F);

        float[] rightAnchor = computeWallAnchorOffset(tRight);
        float[] leftAnchor = computeWallAnchorOffset(tLeft);

        poseStack.pushPose();
        // Lock hands to the wall face orientation so looking around moves only the head!
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDiff));

        renderClimbingHandWithSlime(
                poseStack, buffer, packedLight, player, true,
                0.22F, -0.34F + rightAnchor[0], -0.48F + rightAnchor[1]
        );
        renderClimbingHandWithSlime(
                poseStack, buffer, packedLight, player, false,
                -0.22F, -0.34F + leftAnchor[0], -0.48F + leftAnchor[1]
        );

        poseStack.popPose();
    }

    /**
     * Computes (offsetY, pullBackZ) for a hand over one climb cycle t in [0, 1):
     * - For t in [0, 0.65]: hand & slimeball stay 100% stationary in world Y on the block face!
     * - For t in (0.65, 1.0): hand peels off the wall (+Z), reaches smoothly up to the next hold, and sticks back on.
     */
    private static float[] computeWallAnchorOffset(float t) {
        final float cycleViewSpan = 0.56F;
        final float halfStanceSpan = 0.5F * 0.65F * cycleViewSpan; // 0.182F
        if (t <= 0.65F) {
            float offsetY = halfStanceSpan - cycleViewSpan * t;
            return new float[]{offsetY, 0.0F};
        } else {
            float s = (t - 0.65F) / 0.35F;
            float smooth = s * s * (3.0F - 2.0F * s);
            float offsetY = Mth.lerp(smooth, -halfStanceSpan, halfStanceSpan);
            float pullBackZ = Mth.sin(s * (float) Math.PI) * 0.14F;
            return new float[]{offsetY, pullBackZ};
        }
    }

    /**
     * Detects which horizontal block face the player is pressed against so the hands face straight into the wall.
     */
    private static float findClimbedWallYaw(Player player, float partialTick) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        double probe = Math.max(0.02D, 0.08D * player.getScale());
        float sumX = 0.0F;
        float sumZ = 0.0F;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            AABB shifted = box.move(dir.getStepX() * probe, 0.0D, dir.getStepZ() * probe);
            if (!level.noCollision(player, shifted)) {
                sumX += dir.getStepX();
                sumZ += dir.getStepZ();
            }
        }

        if (sumX != 0.0F || sumZ != 0.0F) {
            return (float) (Mth.atan2(-sumX, sumZ) * Mth.RAD_TO_DEG);
        }
        return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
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
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 8.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-32.0F));
        poseStack.scale(0.68F, 0.68F, 0.68F);

        // Arm (rotated 180 around Y so inner palm presses against the wall)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        renderCleanArm(poseStack, buffer, packedLight, player, rightHand);
        poseStack.popPose();

        // Slimeball squished between the palm and the wall block
        poseStack.pushPose();
        poseStack.translate(-side * 0.03F, 0.58F, -0.09F);
        poseStack.scale(0.38F, 0.38F, 0.38F);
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

    /**
     * Renders 10 vanilla-style 9x9 Wing stamina icons directly in the Hunger Bar slot (right side above hotbar),
     * cleanly shifting mount hearts one row above via Gui.rightHeight so nothing overlaps.
     */
    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.VEHICLE_HEALTH)) {
            return;
        }
        if (Config.FLIGHT_STAMINA_SECONDS.get() <= 0.0D) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) {
            return;
        }

        if (!(mc.player.getVehicle() instanceof LivingEntity mount)
                || !SizeManager.isTiny(mc.player)
                || !MountController.isFlyingMount(mount)) {
            return;
        }

        double stamina = MountController.getFlightStamina(mount);
        boolean exhausted = MountController.isFlightExhausted(mount);

        GuiGraphics gui = event.getGuiGraphics();
        int rightAnchorX = gui.guiWidth() / 2 + 91;
        int baseY = gui.guiHeight() - mc.gui.rightHeight;
        int points = Mth.clamp((int) Math.ceil(stamina * 20.0D), 0, 20);
        boolean lowOrTired = exhausted || stamina <= MountController.EXHAUSTION_RECOVERY_THRESHOLD;

        ResourceLocation fullTex = exhausted ? WING_EXHAUSTED : WING_FULL;
        ResourceLocation halfTex = exhausted ? WING_EXHAUSTED_HALF : WING_HALF;

        RenderSystem.enableBlend();
        for (int i = 0; i < 10; i++) {
            int iconX = rightAnchorX - i * 8 - 9;
            int iconY = baseY;

            // Subtle vanilla hunger-style jitter when low on stamina or exhausted
            if (lowOrTired && (mc.player.tickCount + i * 3) % 6 < 2) {
                iconY += ((mc.player.tickCount + i) % 3) - 1;
            }

            gui.blit(WING_EMPTY, iconX, iconY, 0, 0, 9, 9, 9, 9);
            if (i * 2 + 1 < points) {
                gui.blit(fullTex, iconX, iconY, 0, 0, 9, 9, 9, 9);
            } else if (i * 2 + 1 == points) {
                gui.blit(halfTex, iconX, iconY, 0, 0, 9, 9, 9, 9);
            }
        }
        RenderSystem.disableBlend();

        // Push mount hearts cleanly 10px higher (just like Armor sits above Player Health on the left!)
        mc.gui.rightHeight += 10;
    }
}

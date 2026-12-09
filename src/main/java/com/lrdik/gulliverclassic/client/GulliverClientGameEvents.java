package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.event.GulliverEvents;
import com.lrdik.gulliverclassic.size.SizeManager;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = GulliverClassic.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class GulliverClientGameEvents {
    private static float shakeIntensity = 0.0F;
    private static int shakeTicks = 0;
    private static int shakeMaxTicks = 1;
    private static boolean wasPlayerInAir = false;
    private static float peakFallSpeed = 0.0F;

    private GulliverClientGameEvents() {
    }

    private static void triggerCameraShake(float intensity, int durationTicks) {
        if (!Config.ENABLE_GIANT_CAMERA_SHAKE.get()) {
            return;
        }
        if (intensity >= shakeIntensity * ((float) shakeTicks / Math.max(1, shakeMaxTicks))) {
            shakeIntensity = Mth.clamp(intensity, 0.0F, 2.8F);
            shakeTicks = Math.max(1, durationTicks);
            shakeMaxTicks = shakeTicks;
        }
    }

    @SubscribeEvent
    public static void onClientPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() || !GulliverPlayerLayer.isClimbingWall(player)) {
            return;
        }
        Vec3 wallNormal = GulliverEvents.findClimbedWallNormal(player);
        if (wallNormal != null) {
            float wallYaw = (float) (Math.atan2(-wallNormal.x, wallNormal.z) * Mth.RAD_TO_DEG);
            // Lock torso/legs/arms facing straight into the wall so ONLY the head turns when looking around!
            player.yBodyRot = Mth.approachDegrees(player.yBodyRotO, wallYaw, 55.0F);
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) {
                shakeIntensity = 0.0F;
            }
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !Config.ENABLE_GIANT_CAMERA_SHAKE.get()) {
            wasPlayerInAir = false;
            peakFallSpeed = 0.0F;
            return;
        }

        // 1) Self giant footsteps & landing impact rumble
        if (SizeManager.isGiant(player)) {
            double scale = SizeManager.getCurrentScale(player);
            if (!player.onGround() && !player.isInWater() && !player.getAbilities().flying) {
                wasPlayerInAir = true;
                peakFallSpeed = Math.max(peakFallSpeed, (float) Math.max(0.0D, -player.getDeltaMovement().y));
            } else {
                if (wasPlayerInAir && peakFallSpeed > 0.28F) {
                    float impact = Mth.clamp(peakFallSpeed * 1.4F * (float) (scale / 3.0D), 0.45F, 2.5F);
                    triggerCameraShake(impact, 9);
                }
                wasPlayerInAir = false;
                peakFallSpeed = 0.0F;
            }

            if (player.onGround() && !player.isShiftKeyDown()) {
                double strideDist = 1.15D * Math.sqrt(scale);
                int prevStep = (int) Math.floor(player.walkDistO / strideDist);
                int currStep = (int) Math.floor(player.walkDist / strideDist);
                if (currStep > prevStep) {
                    triggerCameraShake((float) Mth.clamp(0.16D + scale * 0.045D, 0.22D, 0.55D), 5);
                }
            }
        } else {
            wasPlayerInAir = false;
            peakFallSpeed = 0.0F;
        }

        // 2) Nearby giant mob/player footsteps rumble (extra intense when you are tiny!)
        if (player.tickCount % 2 == 0) {
            var nearbyGiants = mc.level.getEntitiesOfClass(
                    LivingEntity.class,
                    player.getBoundingBox().inflate(24.0D),
                    e -> e != player && e.isAlive() && e.onGround() && SizeManager.isGiant(e)
            );
            for (LivingEntity giant : nearbyGiants) {
                double giantScale = SizeManager.getCurrentScale(giant);
                double strideDist = 1.15D * Math.sqrt(giantScale);
                int prevStep = (int) Math.floor(giant.walkDistO / strideDist);
                int currStep = (int) Math.floor(giant.walkDist / strideDist);
                if (currStep > prevStep) {
                    double dist = Math.sqrt(player.distanceToSqr(giant));
                    double maxRange = 10.0D + giantScale * 3.0D;
                    if (dist < maxRange) {
                        float falloff = (float) (1.0D - dist / maxRange);
                        float selfTinyBoost = SizeManager.isTiny(player) ? 1.45F : 1.0F;
                        triggerCameraShake((float) (0.28D + giantScale * 0.08D) * falloff * selfTinyBoost, 6);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0 || shakeIntensity <= 0.001F || !Config.ENABLE_GIANT_CAMERA_SHAKE.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        float pt = (float) event.getPartialTick();
        float progress = Math.max(0.0F, (shakeTicks - pt) / (float) shakeMaxTicks);
        float amp = shakeIntensity * progress * progress;
        float t = (mc.player.tickCount + pt) * 1.9F;

        event.setPitch(event.getPitch() + Mth.sin(t * 2.3F) * amp * 1.15F);
        event.setYaw(event.getYaw() + Mth.cos(t * 1.9F) * amp * 0.75F);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.7F) * amp * 1.35F);
    }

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
     * 1) Holding the large Paper parachute overhead (locked to body while head turns freely).
     * 2) 2D block-anchored Slimeball wall climbing (vertical + left/right lateral stepping on the wall).
     * 3) Balancing & water-paddling hands while drifting on the Lily Pad raft.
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

        boolean climbingSlime = GulliverPlayerLayer.isClimbingWithSlime(player);
        boolean climbingHoney = !climbingSlime && GulliverPlayerLayer.isClimbingHoney(player);
        if (climbingSlime || climbingHoney) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
                renderFirstPersonSlimeClimb(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        player,
                        event.getPartialTick(),
                        event.getInterpolatedPitch(),
                        climbingSlime
                );
            }
            return;
        }

        if (GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
                renderFirstPersonLilyPadHands(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        player,
                        event.getPartialTick()
                );
            }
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
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch * 0.94F));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDiff * 0.85F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway));

        poseStack.pushPose();
        poseStack.translate(0.18F, -0.10F, -0.36F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(9.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.62F, 0.72F, 0.62F);
        renderCleanArm(poseStack, buffer, packedLight, player, true);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(-0.18F, -0.10F, -0.36F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-9.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.62F, 0.72F, 0.62F);
        renderCleanArm(poseStack, buffer, packedLight, player, false);
        poseStack.popPose();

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

    /**
     * 2D wall-anchored Slimeball climbing:
     * Calm 0.48-block cycle driven by BOTH vertical Y AND lateral X/Z position along the wall face!
     * Moving up steps hands vertically; crawling left/right steps hands sideways across the block;
     * holding ONLY Shift freezes both hands motionless on the block.
     */
    private static void renderFirstPersonSlimeClimb(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float partialTick,
            float pitch,
            boolean withSlimeball
    ) {
        double px = Mth.lerp(partialTick, player.xo, player.getX());
        double py = Mth.lerp(partialTick, player.yo, player.getY());
        double pz = Mth.lerp(partialTick, player.zo, player.getZ());

        float viewYaw = player.getViewYRot(partialTick);
        Vec3 wallNormal = GulliverEvents.findClimbedWallNormal(player);
        float wallYaw = wallNormal != null
                ? (float) (Mth.atan2(-wallNormal.x, wallNormal.z) * Mth.RAD_TO_DEG)
                : Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float yawDiff = Mth.wrapDegrees(viewYaw - wallYaw);

        // Project world position onto the wall's horizontal right-tangent vector
        float wallRad = wallYaw * Mth.DEG_TO_RAD;
        double wallRightX = -Mth.cos(wallRad);
        double wallRightZ = -Mth.sin(wallRad);
        double wallLateral = px * wallRightX + pz * wallRightZ;

        // Calm, unhurried 0.48-block cycle (~6.5x slower than before!) combining vertical & sideways crawl
        final double verticalCycle = 0.48D;
        final double lateralCycle = 0.40D;

        float tVertR = Mth.positiveModulo((float) (py / verticalCycle), 1.0F);
        float tVertL = Mth.positiveModulo(tVertR + 0.5F, 1.0F);

        float tLatR = Mth.positiveModulo((float) (wallLateral / lateralCycle), 1.0F);
        float tLatL = Mth.positiveModulo(tLatR + 0.5F, 1.0F);

        // Determine whether vertical or lateral motion is dominant right now for the peel-off arc
        double dyTick = Math.abs(player.getY() - player.yo);
        double dLatTick = Math.abs((player.getX() - player.xo) * wallRightX + (player.getZ() - player.zo) * wallRightZ);
        boolean lateralDominant = dLatTick > dyTick * 1.15D;

        float[] vertR = computeWallStep1D(tVertR, 0.42F);
        float[] vertL = computeWallStep1D(tVertL, 0.42F);
        float[] latR = computeWallStep1D(tLatR, 0.28F);
        float[] latL = computeWallStep1D(tLatL, 0.28F);

        float pullR = lateralDominant ? latR[1] : Math.max(vertR[1], latR[1] * 0.6F);
        float pullL = lateralDominant ? latL[1] : Math.max(vertL[1], latL[1] * 0.6F);

        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDiff));

        renderClimbingHandWithSlime(
                poseStack, buffer, packedLight, player, true,
                0.22F + latR[0], -0.34F + vertR[0], -0.48F + pullR, withSlimeball
        );
        renderClimbingHandWithSlime(
                poseStack, buffer, packedLight, player, false,
                -0.22F + latL[0], -0.34F + vertL[0], -0.48F + pullL, withSlimeball
        );

        poseStack.popPose();
    }

    /**
     * 1D block-anchored step along a wall axis (vertical Y or lateral X):
     * - For t in [0, 0.65]: hand stays anchored to the block coordinate (moves inversely as body advances).
     * - For t in (0.65, 1.0): hand peels off the block (+Z), reaches smoothly to the next hold, and sticks.
     */
    private static float[] computeWallStep1D(float t, float viewSpan) {
        float halfStance = 0.5F * 0.65F * viewSpan;
        if (t <= 0.65F) {
            float offset = halfStance - viewSpan * t;
            return new float[]{offset, 0.0F};
        } else {
            float s = (t - 0.65F) / 0.35F;
            float smooth = s * s * (3.0F - 2.0F * s);
            float offset = Mth.lerp(smooth, -halfStance, halfStance);
            float pullBackZ = Mth.sin(s * (float) Math.PI) * 0.13F;
            return new float[]{offset, pullBackZ};
        }
    }

    private static void renderClimbingHandWithSlime(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            boolean rightHand,
            float x,
            float y,
            float z,
            boolean withSlimeball
    ) {
        float side = rightHand ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 8.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-32.0F));
        poseStack.scale(0.68F, 0.68F, 0.68F);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        renderCleanArm(poseStack, buffer, packedLight, player, rightHand);
        poseStack.popPose();

        if (withSlimeball) {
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
        }

        poseStack.popPose();
    }

    /**
     * First-person balancing & gentle water-paddling hands when riding the Lily Pad raft!
     */
    private static void renderFirstPersonLilyPadHands(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float partialTick
    ) {
        float age = player.tickCount + partialTick;
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        float paddleAmount = (float) Mth.clamp(Math.hypot(dx, dz) * 22.0D, 0.0D, 1.0D);

        float wave = Mth.sin(age * 0.16F) * 0.025F;
        float strokePhase = age * 0.24F;
        float sweepZ = Mth.sin(strokePhase) * 0.09F * paddleAmount;
        float dipY = -Math.max(0.0F, Mth.cos(strokePhase)) * 0.055F * paddleAmount;
        float spreadX = Mth.cos(strokePhase) * 0.045F * paddleAmount;

        float submergePushY = player.isShiftKeyDown() ? -0.06F : 0.0F;

        renderLilyPadArm(poseStack, buffer, packedLight, player, true,
                0.38F + spreadX, -0.52F + wave + dipY + submergePushY, -0.52F - sweepZ, paddleAmount);
        renderLilyPadArm(poseStack, buffer, packedLight, player, false,
                -0.38F - spreadX, -0.52F - wave + dipY + submergePushY, -0.52F - sweepZ, paddleAmount);
    }

    private static void renderLilyPadArm(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            boolean rightHand,
            float x,
            float y,
            float z,
            float paddleAmount
    ) {
        float side = rightHand ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * (16.0F + paddleAmount * 8.0F)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-58.0F - paddleAmount * 12.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.66F, 0.66F, 0.66F);
        renderCleanArm(poseStack, buffer, packedLight, player, rightHand);
        poseStack.popPose();
    }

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
     * Renders the Lily Pad raft beneath the player's feet in first-person view when looking down,
     * tilting gently with movement & waves.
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

        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        float speedFactor = (float) Mth.clamp(Math.hypot(dx, dz) * 18.0D, 0.0D, 1.0D);

        float scale = player.getScale();
        float ageInTicks = player.tickCount + pt;
        int light = LevelRenderer.getLightColor(player.level(), player.blockPosition());

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float waveRoll = Mth.sin(ageInTicks * (0.16F + speedFactor * 0.14F)) * (2.5F + speedFactor * 3.5F);
        float submergeTilt = player.isShiftKeyDown() ? 6.0F : -speedFactor * 3.5F;
        float wavePitch = Mth.cos(ageInTicks * 0.13F) * 2.0F + submergeTilt;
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

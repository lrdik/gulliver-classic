package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.event.GulliverEvents;
import com.lrdik.gulliverclassic.size.SizeManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class GulliverPlayerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ItemStack PAPER_STACK = new ItemStack(Items.PAPER);
    public static final ItemStack LILY_PAD_STACK = new ItemStack(Items.LILY_PAD);
    public static final ItemStack SLIME_BALL_STACK = new ItemStack(Items.SLIME_BALL);

    public GulliverPlayerLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible() || !SizeManager.isTiny(player)) {
            return;
        }

        var itemRenderer = Minecraft.getInstance().getItemRenderer();

        // Paper parachute resting directly on the stretched hands, ~2.5 pixels above the head/hat
        if (isHoldingPaperOverhead(player)) {
            poseStack.pushPose();
            float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 4.5F : 0.0F;
            float crouchOffset = player.isCrouching() ? 0.20F : 0.0F;
            poseStack.translate(0.0F, -0.64F + crouchOffset, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            poseStack.scale(2.15F, 2.15F, 2.15F);
            itemRenderer.renderStatic(
                    player,
                    PAPER_STACK,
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

        // Lily pad raft rendered flat right under the soles of the feet with paddling & wave tilt
        if (isOnLilyPadRaft(player)) {
            poseStack.pushPose();
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            float speedFactor = (float) Mth.clamp(Math.hypot(dx, dz) * 18.0D, 0.0D, 1.0D);

            float feetY = player.isCrouching() ? 1.22F : 1.42F;
            float waveRoll = Mth.sin(ageInTicks * (0.16F + speedFactor * 0.14F)) * (2.5F + speedFactor * 3.5F);
            float submergeTilt = player.isShiftKeyDown() ? 6.0F : -speedFactor * 3.5F;
            float wavePitch = Mth.cos(ageInTicks * 0.13F) * 2.0F + submergeTilt;

            poseStack.translate(0.0F, feetY, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(waveRoll));
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F + wavePitch));
            poseStack.scale(2.15F, 2.15F, 2.15F);
            itemRenderer.renderStatic(
                    player,
                    LILY_PAD_STACK,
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
    }

    public static boolean isHoldingPaperOverhead(Player player) {
        return Config.ENABLE_PAPER_GLIDING.get()
                && SizeManager.isTiny(player)
                && isHolding(player, Items.PAPER)
                && !player.isInWater()
                && !player.isFallFlying();
    }

    public static boolean isClimbingWithSlime(Player player) {
        if (!Config.ENABLE_SLIME_CLIMBING.get()
                || !SizeManager.isTiny(player)
                || !isHolding(player, Items.SLIME_BALL)) {
            return false;
        }
        if (player.horizontalCollision) {
            return true;
        }
        if (GulliverEvents.findClimbedWallNormal(player) == null) {
            return false;
        }
        // Remote players don't receive horizontalCollision on clients, so rely on wall proximity + air/vertical motion
        if (!player.isLocalPlayer()) {
            return !player.onGround() || player.getY() > player.yo + 0.004D;
        }
        // Local player: keep climbing pose active while clinging (Shift) OR slowly descending down the wall
        return !player.onGround()
                && (player.isShiftKeyDown() || player.getDeltaMovement().y <= 0.08D);
    }

    public static boolean isClimbingHoney(Player player) {
        if (!Config.ENABLE_HONEY_AND_COBWEBS.get()
                || !SizeManager.isTiny(player)
                || isHolding(player, Items.SLIME_BALL)) {
            return false;
        }
        if (!GulliverEvents.isTouchingHoneyBlock(player)) {
            return false;
        }
        if (player.horizontalCollision) {
            return true;
        }
        if (!player.isLocalPlayer()) {
            return !player.onGround() || player.getY() > player.yo + 0.004D;
        }
        return !player.onGround() && (player.isShiftKeyDown() || player.getDeltaMovement().y <= 0.08D);
    }

    public static boolean isClimbingWall(Player player) {
        return isClimbingWithSlime(player) || isClimbingHoney(player);
    }

    public static boolean isOnLilyPadRaft(Player player) {
        if (!Config.ENABLE_LILY_PAD_RAFT.get() || !SizeManager.isTiny(player) || !isHolding(player, Items.LILY_PAD)) {
            return false;
        }
        if (player.isInWater()) {
            return true;
        }
        Level level = player.level();
        BlockPos pos = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        return level.getFluidState(pos).is(FluidTags.WATER)
                || level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    private static boolean isHolding(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }
}

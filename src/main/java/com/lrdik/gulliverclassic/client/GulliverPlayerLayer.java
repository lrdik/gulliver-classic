package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.Config;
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
    private static final ItemStack PAPER_STACK = new ItemStack(Items.PAPER);
    private static final ItemStack LILY_PAD_STACK = new ItemStack(Items.LILY_PAD);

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

        // Paper parachute held overhead
        if (isHoldingPaperOverhead(player)) {
            poseStack.pushPose();
            // PlayerModel Y points downward: 0 is shoulder/head base, negative is above head
            float sway = !player.onGround() ? Mth.sin(ageInTicks * 0.25F) * 6.0F : 0.0F;
            poseStack.translate(0.0F, -0.78F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(1.55F, 1.55F, 1.55F);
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

        // Lily pad raft rendered flat under the player's feet on water
        if (isOnLilyPadRaft(player)) {
            poseStack.pushPose();
            // PlayerModel feet are at Y = 1.5F
            poseStack.translate(0.0F, 1.48F, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(2.1F, 2.1F, 2.1F);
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
        return Config.ENABLE_SLIME_CLIMBING.get()
                && SizeManager.isTiny(player)
                && isHolding(player, Items.SLIME_BALL)
                && player.horizontalCollision
                && !player.onGround();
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

package com.lrdik.gulliverclassic.mixin;

import com.lrdik.gulliverclassic.client.GulliverPlayerLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    /**
     * Hides the duplicate held Paper or Lily Pad in third-person hands when it is already
     * rendered overhead as a parachute or underfoot as a raft.
     */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void gulliverclassic$hideRelocatedHandItem(
            LivingEntity livingEntity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo ci
    ) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }

        if (itemStack.is(Items.PAPER) && GulliverPlayerLayer.isHoldingPaperOverhead(player)) {
            ci.cancel();
        } else if (itemStack.is(Items.LILY_PAD) && GulliverPlayerLayer.isOnLilyPadRaft(player)) {
            ci.cancel();
        }
    }
}

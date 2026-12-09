package com.lrdik.gulliverclassic.item;

import com.lrdik.gulliverclassic.advancement.GulliverAdvancements;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

/**
 * Balanced mid-game wand that resizes mobs (0.25x - 4.0x):
 * - Right-click mob: shrink by half
 * - Shift + Right-click mob: grow by 2x
 * - Cannot resize bosses or 100+ HP entities; has 24 durability (repaired with Amethyst Shards) and 2.5s cooldown.
 */
public class GulliverWandItem extends Item {
    private static final double WAND_MIN_SCALE = 0.25D;
    private static final double WAND_MAX_SCALE = 4.0D;
    private static final int COOLDOWN_TICKS = 50;

    public GulliverWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.AMETHYST_SHARD) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }

        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (isTooPowerful(target)) {
            player.displayClientMessage(Component.translatable("message.gulliverclassic.wand_too_powerful"), true);
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.7F, 0.55F);
            return InteractionResult.FAIL;
        }

        boolean grow = player.isShiftKeyDown();
        double currentBase = SizeManager.getBaseScale(target);
        double minAllowed = Math.max(WAND_MIN_SCALE, SizeManager.clampScale(WAND_MIN_SCALE));
        double maxAllowed = Math.min(WAND_MAX_SCALE, SizeManager.clampScale(WAND_MAX_SCALE));
        double nextScale = grow
                ? Math.min(maxAllowed, currentBase * 2.0D)
                : Math.max(minAllowed, currentBase * 0.5D);

        if (Math.abs(nextScale - currentBase) < 0.01D) {
            player.displayClientMessage(Component.translatable("message.gulliverclassic.wand_limit_reached"), true);
            return InteractionResult.FAIL;
        }

        SizeManager.setBaseScale(target, nextScale);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

        if (!player.getAbilities().instabuild) {
            EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            stack.hurtAndBreak(1, player, slot);
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    grow ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE,
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5D,
                    target.getZ(),
                    16,
                    target.getBbWidth() * 0.5D,
                    target.getBbHeight() * 0.4D,
                    target.getBbWidth() * 0.5D,
                    0.04D
            );
            serverLevel.playSound(
                    null,
                    target.getX(),
                    target.getY(),
                    target.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS,
                    0.95F,
                    grow ? 0.72F : 1.55F
            );
        }

        player.displayClientMessage(
                Component.translatable("message.gulliverclassic.wand_resized", target.getDisplayName(), formatScale(nextScale)),
                true
        );
        if (player instanceof ServerPlayer serverPlayer) {
            GulliverAdvancements.grant(serverPlayer, "wand_master", "used_wand");
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.gulliverclassic.gulliver_wand_shrink").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.gulliverclassic.gulliver_wand_grow").withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.gulliverclassic.gulliver_wand_limits").withStyle(ChatFormatting.GRAY));
    }

    private static boolean isTooPowerful(LivingEntity target) {
        if (target instanceof Player) {
            return true;
        }
        if (target instanceof EnderDragon
                || target instanceof WitherBoss
                || target instanceof Warden
                || target instanceof ElderGuardian) {
            return true;
        }
        return target.getMaxHealth() >= 100.0F;
    }

    private static String formatScale(double scale) {
        if (scale >= 1.0D && Math.abs(scale - Math.round(scale)) < 0.001D) {
            return String.format(Locale.ROOT, "%.0fx", scale);
        }
        return String.format(Locale.ROOT, "%.2fx", scale).replaceAll("0+x$", "x").replaceAll("\\.x$", "x");
    }
}

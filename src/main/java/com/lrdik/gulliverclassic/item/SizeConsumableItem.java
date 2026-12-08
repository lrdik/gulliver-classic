package com.lrdik.gulliverclassic.item;

import com.lrdik.gulliverclassic.advancement.GulliverAdvancements;
import com.lrdik.gulliverclassic.effect.ModEffects;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class SizeConsumableItem extends Item {
    public enum Kind {
        GROWTH_STEW,
        SHRINK_STEW,
        GIANT_ELIXIR,
        TINY_ELIXIR,
        EQUILIBRIUM_ELIXIR
    }

    private final Kind kind;

    public SizeConsumableItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind == Kind.GIANT_ELIXIR || kind == Kind.TINY_ELIXIR || kind == Kind.EQUILIBRIUM_ELIXIR;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            switch (kind) {
                case GROWTH_STEW -> {
                    player.addEffect(new MobEffectInstance(ModEffects.EMBIGGENING, 900, 0));
                    player.getFoodData().eat(4, 0.4F);
                    GulliverAdvancements.grant(player, "root", "changed_size");
                }
                case SHRINK_STEW -> {
                    player.addEffect(new MobEffectInstance(ModEffects.MINIFYING, 900, 0));
                    player.getFoodData().eat(4, 0.4F);
                    GulliverAdvancements.grant(player, "root", "changed_size");
                }
                case GIANT_ELIXIR -> {
                    double next = SizeManager.clampScale(SizeManager.getBaseScale(player) * 2.0D);
                    SizeManager.setBaseScale(player, next);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.75F);
                    player.displayClientMessage(
                            Component.translatable("message.gulliverclassic.permanent_size", formatScale(next)),
                            true
                    );
                    GulliverAdvancements.grant(player, "root", "changed_size");
                    GulliverAdvancements.grant(player, "forever_changed", "elixir");
                }
                case TINY_ELIXIR -> {
                    double next = SizeManager.clampScale(SizeManager.getBaseScale(player) * 0.5D);
                    SizeManager.setBaseScale(player, next);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.55F);
                    player.displayClientMessage(
                            Component.translatable("message.gulliverclassic.permanent_size", formatScale(next)),
                            true
                    );
                    GulliverAdvancements.grant(player, "root", "changed_size");
                    GulliverAdvancements.grant(player, "forever_changed", "elixir");
                }
                case EQUILIBRIUM_ELIXIR -> {
                    player.removeEffect(ModEffects.EMBIGGENING);
                    player.removeEffect(ModEffects.MINIFYING);
                    SizeManager.resetBaseScale(player);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.0F);
                    player.displayClientMessage(
                            Component.translatable("message.gulliverclassic.size_restored"),
                            true
                    );
                }
            }
        }

        Item container = (kind == Kind.GROWTH_STEW || kind == Kind.SHRINK_STEW) ? Items.BOWL : Items.GLASS_BOTTLE;
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                return new ItemStack(container);
            }
            ItemStack returned = new ItemStack(container);
            if (!player.getInventory().add(returned)) {
                player.drop(returned, false);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = switch (kind) {
            case GROWTH_STEW -> "tooltip.gulliverclassic.growth_stew";
            case SHRINK_STEW -> "tooltip.gulliverclassic.shrink_stew";
            case GIANT_ELIXIR -> "tooltip.gulliverclassic.giant_elixir";
            case TINY_ELIXIR -> "tooltip.gulliverclassic.tiny_elixir";
            case EQUILIBRIUM_ELIXIR -> "tooltip.gulliverclassic.equilibrium_elixir";
        };
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    private static String formatScale(double scale) {
        if (scale >= 1.0D && Math.abs(scale - Math.round(scale)) < 0.001D) {
            return String.format(Locale.ROOT, "%.0fx", scale);
        }
        return String.format(Locale.ROOT, "%.3fx", scale).replaceAll("0+x$", "x").replaceAll("\\.x$", "x");
    }
}

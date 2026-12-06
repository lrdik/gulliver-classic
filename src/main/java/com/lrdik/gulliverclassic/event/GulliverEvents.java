package com.lrdik.gulliverclassic.event;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.command.SizeCommand;
import com.lrdik.gulliverclassic.effect.ModEffects;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

public final class GulliverEvents {

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        SizeCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living) {
            SizeManager.updateEntityScale(living);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        // Keep base size across dimension travel; reset on death (classic Gulliver behavior)
        if (!event.isWasDeath()) {
            double oldBase = SizeManager.getBaseScale(event.getOriginal());
            SizeManager.setBaseScale(event.getEntity(), oldBase);
        } else {
            SizeManager.resetBaseScale(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onEffectAdded(MobEffectEvent.Added event) {
        if (isSizeEffect(event.getEffectInstance().getEffect().value())) {
            SizeManager.updateEntityScale(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffectInstance() != null && isSizeEffect(event.getEffectInstance().getEffect().value())) {
            // Delay refresh by clearing after removal happens, or schedule next tick via server
            LivingEntity entity = event.getEntity();
            if (!entity.level().isClientSide() && entity.getServer() != null) {
                entity.getServer().execute(() -> SizeManager.updateEntityScale(entity));
            }
        }
    }

    @SubscribeEvent
    public void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null && isSizeEffect(event.getEffectInstance().getEffect().value())) {
            LivingEntity entity = event.getEntity();
            if (!entity.level().isClientSide() && entity.getServer() != null) {
                entity.getServer().execute(() -> SizeManager.updateEntityScale(entity));
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSpectator() || player.getAbilities().flying) {
            return;
        }

        if (SizeManager.isTiny(player)) {
            handlePaperGliding(player);
            handleSlimeClimbing(player);
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player
                && Config.ENABLE_PAPER_GLIDING.get()
                && SizeManager.isTiny(player)
                && isHolding(player, Items.PAPER)) {
            event.setDamageMultiplier(0.0F);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!Config.ENABLE_STRING_RIDING.get()) {
            return;
        }

        Player player = event.getEntity();
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }

        if (event.getItemStack().is(Items.STRING)
                && SizeManager.isTiny(player)
                && !player.isPassenger()
                && SizeManager.getCurrentScale(target) >= SizeManager.getCurrentScale(player) * 1.5D) {
            if (!player.level().isClientSide()) {
                player.startRiding(target, true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!Config.ENABLE_GIANT_STOMPING.get()) {
            return;
        }

        if (!(event.getEntity() instanceof LivingEntity giant) || giant.level().isClientSide()) {
            return;
        }

        if (!SizeManager.isGiant(giant) || !giant.onGround() || giant.tickCount % 5 != 0) {
            return;
        }

        // Only stomp when actually moving
        if (giant.getDeltaMovement().horizontalDistanceSqr() < 0.002D) {
            return;
        }

        double giantScale = SizeManager.getCurrentScale(giant);
        AABB footBox = giant.getBoundingBox().inflate(0.1D, 0.05D, 0.1D);
        List<LivingEntity> victims = giant.level().getEntitiesOfClass(
                LivingEntity.class,
                footBox,
                other -> other != giant
                        && other.isAlive()
                        && !giant.isPassengerOfSameVehicle(other)
                        && giantScale >= SizeManager.getCurrentScale(other) * 2.5D
        );

        float stompDamage = (float) Math.max(2.0D, giantScale * 1.5D);
        for (LivingEntity victim : victims) {
            if (giant instanceof Player player) {
                victim.hurt(giant.damageSources().playerAttack(player), stompDamage);
            } else {
                victim.hurt(giant.damageSources().mobAttack(giant), stompDamage);
            }
        }
    }

    private static void handlePaperGliding(Player player) {
        if (!Config.ENABLE_PAPER_GLIDING.get()) {
            return;
        }
        if (!isHolding(player, Items.PAPER) || player.onGround() || player.isInWater() || player.isFallFlying()) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        if (motion.y < -0.08D) {
            // Classic Gulliver paper parachute: slow descent + slight forward drift
            Vec3 look = player.getLookAngle();
            double horizontalBoost = 0.015D;
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    -0.08D,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
        }
    }

    private static void handleSlimeClimbing(Player player) {
        if (!Config.ENABLE_SLIME_CLIMBING.get()) {
            return;
        }
        if (!isHolding(player, Items.SLIME_BALL) || !player.horizontalCollision) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        double climbY = player.isShiftKeyDown() ? 0.0D : 0.14D;
        player.setDeltaMovement(motion.x, climbY, motion.z);
        player.resetFallDistance();
    }

    private static boolean isHolding(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }

    private static boolean isSizeEffect(Object effect) {
        return effect == ModEffects.EMBIGGENING.get() || effect == ModEffects.MINIFYING.get();
    }
}

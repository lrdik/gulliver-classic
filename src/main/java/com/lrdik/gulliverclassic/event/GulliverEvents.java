package com.lrdik.gulliverclassic.event;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.command.SizeCommand;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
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
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSpectator()) {
            return;
        }

        if (!player.getAbilities().flying && SizeManager.isTiny(player)) {
            handlePaperGliding(player);
            handleSlimeClimbing(player);
            handleLilyPadRaft(player);
        }

        if (!player.level().isClientSide() && SizeManager.isGiant(player)) {
            handleGiantThrow(player);
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!Config.ENABLE_FISHING_GRAPPLE.get()) {
            return;
        }

        Player player = event.getEntity();
        if (!event.getItemStack().is(Items.FISHING_ROD) || !SizeManager.isTiny(player)) {
            return;
        }

        FishingHook hook = player.fishing;
        if (hook == null || hook.isRemoved()) {
            return;
        }

        Level level = player.level();
        boolean anchored = hook.onGround()
                || hook.horizontalCollision
                || hook.verticalCollision
                || hook.getHookedIn() != null
                || !level.noCollision(hook.getBoundingBox().inflate(0.25D));

        if (!anchored) {
            return;
        }

        Vec3 toHook = hook.position().subtract(player.position());
        double dist = toHook.length();
        if (dist < 0.4D) {
            return;
        }

        Vec3 dir = toHook.normalize();
        double pullSpeed = Mth.clamp(0.75D + dist * 0.045D, 0.75D, 1.35D);
        Vec3 launch = new Vec3(
                dir.x * pullSpeed,
                Math.max(0.32D, dir.y * pullSpeed + 0.28D),
                dir.z * pullSpeed
        );

        player.setDeltaMovement(launch);
        player.hurtMarked = true;
        player.resetFallDistance();

        if (!level.isClientSide()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.8F, 1.35F);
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
            return;
        }

        if (!entity.level().isClientSide()
                && Config.ENABLE_GIANT_TRAMPLING.get()
                && SizeManager.isGiant(entity)
                && event.getDistance() >= 2.0F) {
            handleGiantTrampling(entity);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }

        double playerScale = SizeManager.getCurrentScale(player);
        double targetScale = SizeManager.getCurrentScale(target);

        // Tiny player + String -> ride larger mob
        if (Config.ENABLE_STRING_RIDING.get()
                && event.getItemStack().is(Items.STRING)
                && SizeManager.isTiny(player)
                && !player.isPassenger()
                && targetScale >= playerScale * 1.5D) {
            if (!player.level().isClientSide()) {
                player.startRiding(target, true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            event.setCanceled(true);
            return;
        }

        // Giant player + Sneak + empty main hand -> pick up much smaller mob
        if (Config.ENABLE_GIANT_GRAB_THROW.get()
                && event.getHand() == InteractionHand.MAIN_HAND
                && player.isShiftKeyDown()
                && player.getMainHandItem().isEmpty()
                && SizeManager.isGiant(player)
                && player.getPassengers().isEmpty()
                && playerScale >= targetScale * 2.0D) {
            if (!player.level().isClientSide()) {
                target.startRiding(player, true);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 0.6F);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }

        SizeManager.tickEntityScale(living);

        if (!SizeManager.isGiant(living) || !living.onGround()) {
            return;
        }

        if (Config.ENABLE_GIANT_TRAMPLING.get() && living.tickCount % 4 == 0) {
            handleGiantTrampling(living);
        }

        boolean moving = living.walkDist > living.walkDistO + 0.01F
                || living.getDeltaMovement().horizontalDistanceSqr() >= 0.002D;
        if (Config.ENABLE_GIANT_STOMPING.get() && moving && living.tickCount % 5 == 0) {
            handleGiantStomping(living);
        }
    }

    private static void handleGiantStomping(LivingEntity giant) {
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

    private static void handleGiantTrampling(LivingEntity giant) {
        Level level = giant.level();
        if (!(giant instanceof Player) && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        AABB box = giant.getBoundingBox();
        int minX = Mth.floor(box.minX + 0.05D);
        int maxX = Mth.floor(box.maxX - 0.05D);
        int minZ = Mth.floor(box.minZ + 0.05D);
        int maxZ = Mth.floor(box.maxZ - 0.05D);
        // +0.1D handles 15/16-height blocks like farmland so plantY is always the crop/grass above and belowY is the ground block
        int plantY = Mth.floor(box.minY + 0.1D);
        int belowY = plantY - 1;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                // Soft vegetation at feet level
                pos.set(x, plantY, z);
                BlockState feetState = level.getBlockState(pos);
                if (isTrampleablePlant(feetState)) {
                    level.destroyBlock(pos, true, giant);
                }

                // Farmland directly beneath feet
                pos.set(x, belowY, z);
                BlockState belowState = level.getBlockState(pos);
                if (belowState.is(Blocks.FARMLAND)) {
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static boolean isTrampleablePlant(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        return state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.CROPS)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH);
    }

    private static void handleGiantThrow(Player giant) {
        if (!Config.ENABLE_GIANT_GRAB_THROW.get()) {
            return;
        }
        if (!giant.swinging || giant.swingTime != 1 || giant.getPassengers().isEmpty()) {
            return;
        }

        double giantScale = SizeManager.getCurrentScale(giant);
        Entity passenger = giant.getFirstPassenger();
        if (!(passenger instanceof LivingEntity livingPassenger)) {
            return;
        }
        if (giantScale < SizeManager.getCurrentScale(livingPassenger) * 2.0D) {
            return;
        }

        livingPassenger.stopRiding();
        Vec3 look = giant.getLookAngle();
        double throwPower = 1.0D + giantScale * 0.16D;
        livingPassenger.setDeltaMovement(
                look.x * throwPower,
                Math.max(0.35D, look.y * throwPower + 0.25D),
                look.z * throwPower
        );
        livingPassenger.hurtMarked = true;
        giant.level().playSound(null, giant.getX(), giant.getY(), giant.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.55F);
    }

    private static void handlePaperGliding(Player player) {
        if (!Config.ENABLE_PAPER_GLIDING.get()) {
            return;
        }
        if (!isHolding(player, Items.PAPER) || player.onGround() || player.isInWater() || player.isFallFlying()) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        double horizontalBoost = 0.015D;

        if (isOverHeatSource(player)) {
            // Thermal updraft over fire, lit campfire, lava, or magma
            double liftY = Math.min(0.22D, Math.max(motion.y + 0.06D, 0.11D));
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    liftY,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
        } else if (motion.y < -0.08D) {
            // Classic Gulliver paper parachute: slow descent + slight forward drift
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    -0.08D,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
        }
    }

    private static boolean isOverHeatSource(Player player) {
        Level level = player.level();
        BlockPos.MutableBlockPos pos = player.blockPosition().mutable();
        for (int dy = 0; dy <= 8; dy++) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.FIRE)
                    || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.LAVA)
                    || state.is(Blocks.MAGMA_BLOCK)) {
                return true;
            }
            if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE))
                    && state.hasProperty(CampfireBlock.LIT)
                    && state.getValue(CampfireBlock.LIT)) {
                return true;
            }
            // Stop checking if solid block blocks the updraft
            if (dy > 0 && state.isSolidRender(level, pos)) {
                return false;
            }
            pos.move(0, -1, 0);
        }
        return false;
    }

    private static void handleSlimeClimbing(Player player) {
        if (!Config.ENABLE_SLIME_CLIMBING.get()) {
            return;
        }
        if (!isHolding(player, Items.SLIME_BALL) || !player.horizontalCollision) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        // Slower, deliberate wall climbing (~3.3x slower) + firm grip against sideways slip
        double climbY = player.isShiftKeyDown() ? 0.0D : 0.042D;
        player.setDeltaMovement(motion.x * 0.65D, climbY, motion.z * 0.65D);
        player.resetFallDistance();
    }

    private static void handleLilyPadRaft(Player player) {
        if (!Config.ENABLE_LILY_PAD_RAFT.get()) {
            return;
        }

        Level level = player.level();
        boolean holdingLilyPad = isHolding(player, Items.LILY_PAD);

        if (!holdingLilyPad) {
            // Without a lily pad, tiny players sink straight to the bottom and cannot swim up
            if (player.isInWater()) {
                player.setSwimming(false);
                Vec3 motion = player.getDeltaMovement();
                double sinkY = Math.min(motion.y - 0.055D, -0.045D);
                player.setDeltaMovement(
                        motion.x * 0.78D,
                        sinkY,
                        motion.z * 0.78D
                );
            }
            return;
        }

        BlockPos currPos = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        FluidState currFluid = level.getFluidState(currPos);
        BlockPos belowPos = currPos.below();
        FluidState belowFluid = level.getFluidState(belowPos);

        // Shift mechanic on Lily Pad: submerge & brake!
        // Hold Shift to push the lily pad down and dive underwater; release Shift to buoy back up.
        if (player.isShiftKeyDown() && (currFluid.is(FluidTags.WATER) || belowFluid.is(FluidTags.WATER))) {
            player.setSwimming(false);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(
                    motion.x * 0.72D,
                    Math.max(motion.y - 0.025D, -0.045D),
                    motion.z * 0.72D
            );
            player.resetFallDistance();
            return;
        }

        double surfaceY = Double.NaN;
        if (currFluid.is(FluidTags.WATER)) {
            if (level.getFluidState(currPos.above()).is(FluidTags.WATER)) {
                // Underwater with lily pad (and not holding Shift): float smoothly back up to the surface
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x * 0.90D, Math.min(motion.y + 0.05D, 0.12D), motion.z * 0.90D);
                player.resetFallDistance();
                return;
            }
            surfaceY = currPos.getY() + currFluid.getHeight(level, currPos);
        } else if (belowFluid.is(FluidTags.WATER)) {
            double belowSurface = belowPos.getY() + belowFluid.getHeight(level, belowPos);
            if (player.getY() <= belowSurface + 0.22D) {
                surfaceY = belowSurface;
            }
        }

        if (Double.isNaN(surfaceY)) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        // Disable jumping on a floating lily pad leaf
        player.setJumping(false);

        // Smoothly glide/step off the lily pad onto an adjacent shore block (water is ~0.11 below shore)
        if (player.horizontalCollision) {
            player.setDeltaMovement(motion.x, 0.16D, motion.z);
            player.resetFallDistance();
            return;
        }

        // Subtle wave bobbing + smooth surface lock slightly above water plane
        double waveOffset = Math.sin(player.tickCount * 0.16D) * 0.006D;
        double targetSurfaceY = surfaceY + 0.02D + waveOffset;
        double diff = targetSurfaceY - player.getY();
        double nextY;
        if (diff > 0.03D) {
            nextY = Mth.clamp(diff * 0.40D, 0.015D, 0.12D);
        } else if (diff < -0.04D) {
            nextY = Math.max(Math.min(motion.y, 0.02D), -0.035D);
        } else {
            nextY = 0.0D;
            player.setPos(player.getX(), targetSurfaceY, player.getZ());
        }

        // Boat-like water drift & gentle paddling (onGround stays false -> no footsteps or leg-walk swing!)
        double maxRaftSpeed = 0.085D;
        double vx = motion.x * 0.95D;
        double vz = motion.z * 0.95D;
        // Air input on false-onGround gives tiny acceleration (~0.02), which glides smoothly with 0.95 inertia
        double speed = Math.hypot(vx, vz);
        if (speed > maxRaftSpeed) {
            double factor = maxRaftSpeed / speed;
            vx *= factor;
            vz *= factor;
        }

        player.setDeltaMovement(vx, nextY, vz);
        player.setOnGround(false);
        player.resetFallDistance();
    }

    private static boolean isHolding(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }
}

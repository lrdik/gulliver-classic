package com.lrdik.gulliverclassic.event;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.ai.HuntTinyPlayerGoal;
import com.lrdik.gulliverclassic.command.SizeCommand;
import com.lrdik.gulliverclassic.size.SizeManager;
import com.lrdik.gulliverclassic.sound.GulliverSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class GulliverEvents {

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        SizeCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onPlaySoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
        GulliverSounds.handleSoundAtEntity(event);
    }

    @SubscribeEvent
    public void onPlaySoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        GulliverSounds.handleSoundAtPosition(event);
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) {
            return;
        }

        SizeManager.updateEntityScale(living);

        if (living instanceof Cat cat) {
            cat.goalSelector.addGoal(2, new HuntTinyPlayerGoal(cat, 1.30D, 2.5F, 10.0D, true));
        } else if (living instanceof Ocelot ocelot) {
            ocelot.goalSelector.addGoal(2, new HuntTinyPlayerGoal(ocelot, 1.32D, 2.5F, 10.0D, true));
        } else if (living instanceof Fox fox) {
            fox.goalSelector.addGoal(2, new HuntTinyPlayerGoal(fox, 1.30D, 3.0F, 10.0D, true));
        } else if (living instanceof Chicken chicken) {
            chicken.goalSelector.addGoal(2, new HuntTinyPlayerGoal(chicken, 1.25D, 1.5F, 7.0D, false));
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!event.isWasDeath()) {
            double oldBase = SizeManager.getBaseScale(event.getOriginal());
            SizeManager.setBaseScale(event.getEntity(), oldBase);
        } else {
            SizeManager.resetBaseScale(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onLivingVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (!Config.ENABLE_TINY_GRASS_STEALTH.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player) || !SizeManager.isTiny(player)) {
            return;
        }
        if (isHidingInVegetation(player)) {
            event.modifyVisibility(player.isShiftKeyDown() ? 0.08D : 0.25D);
        }
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!Config.ENABLE_TINY_WOOL_SLEEP.get() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        Player player = event.getEntity();
        if (!SizeManager.isTiny(player)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof BedBlock) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.gulliverclassic.bed_too_big"), true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            event.setCanceled(true);
            return;
        }

        if (isWoolSleepBlock(state) && player.getMainHandItem().isEmpty() && !player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                var result = serverPlayer.startSleepInBed(pos);
                result.ifLeft(problem -> {
                    if (problem.getMessage() != null) {
                        serverPlayer.displayClientMessage(problem.getMessage(), true);
                    }
                });
                result.ifRight(unit -> {
                    double sleepY = state.is(BlockTags.WOOL_CARPETS) ? pos.getY() + 0.08D : pos.getY() + 1.02D;
                    serverPlayer.teleportTo(pos.getX() + 0.5D, sleepY, pos.getZ() + 0.5D);
                });
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onCanPlayerSleep(CanPlayerSleepEvent event) {
        if (!Config.ENABLE_TINY_WOOL_SLEEP.get()) {
            return;
        }

        ServerPlayer player = event.getEntity();
        BlockState state = event.getState();
        if (!SizeManager.isTiny(player) || !isWoolSleepBlock(state)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();

        if (!level.dimensionType().natural()) {
            event.setProblem(Player.BedSleepingProblem.NOT_POSSIBLE_HERE);
            return;
        }
        if (player.position().distanceToSqr(Vec3.atCenterOf(pos)) > 9.0D) {
            event.setProblem(Player.BedSleepingProblem.TOO_FAR_AWAY);
            return;
        }

        BlockPos sleepAirPos = state.is(BlockTags.WOOL_CARPETS) ? pos : pos.above();
        if (!state.is(BlockTags.WOOL_CARPETS) && level.getBlockState(sleepAirPos).isSuffocating(level, sleepAirPos)) {
            event.setProblem(Player.BedSleepingProblem.OBSTRUCTED);
            return;
        }

        player.setRespawnPosition(level.dimension(), sleepAirPos, player.getYRot(), true, true);

        if (level.isDay()) {
            event.setProblem(Player.BedSleepingProblem.NOT_POSSIBLE_NOW);
            return;
        }

        if (!player.isCreative()) {
            Vec3 center = Vec3.atBottomCenterOf(sleepAirPos);
            AABB dangerBox = new AABB(
                    center.x - 8.0D, center.y - 5.0D, center.z - 8.0D,
                    center.x + 8.0D, center.y + 5.0D, center.z + 8.0D
            );
            List<Monster> monsters = level.getEntitiesOfClass(
                    Monster.class,
                    dangerBox,
                    m -> m.isPreventingPlayerRest(player)
            );
            if (!monsters.isEmpty()) {
                event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
                return;
            }
        }

        event.setProblem(null);
    }

    @SubscribeEvent
    public void onCanContinueSleeping(CanContinueSleepingEvent event) {
        if (!Config.ENABLE_TINY_WOOL_SLEEP.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player) || !SizeManager.isTiny(player)) {
            return;
        }
        if (event.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_HERE) {
            player.getSleepingPos().ifPresent(pos -> {
                BlockState state = player.level().getBlockState(pos);
                if (isWoolSleepBlock(state) && !player.level().isDay()) {
                    event.setContinueSleeping(true);
                }
            });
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
                && SizeManager.isGiant(entity)
                && event.getDistance() >= 1.5F) {
            GulliverSounds.playGiantLanding(entity, event.getDistance());
            if (Config.ENABLE_GIANT_TRAMPLING.get() && event.getDistance() >= 2.0F) {
                handleGiantTrampling(entity);
            }
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!Config.ENABLE_GIANT_GRAB_THROW.get()) {
            return;
        }

        Player player = event.getEntity();
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }

        double playerScale = SizeManager.getCurrentScale(player);
        double targetScale = SizeManager.getCurrentScale(target);

        if (event.getHand() == InteractionHand.MAIN_HAND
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

        if (Config.ENABLE_TINY_GRASS_STEALTH.get()
                && living instanceof Mob mob
                && mob.tickCount % 20 == 0
                && mob.getTarget() instanceof Player prey
                && SizeManager.isTiny(prey)
                && prey.isShiftKeyDown()
                && isHidingInVegetation(prey)
                && mob.distanceToSqr(prey) > 6.25D) {
            mob.setTarget(null);
        }

        if (!SizeManager.isGiant(living) || !living.onGround()) {
            return;
        }

        GulliverSounds.tickGiantFootstep(living);

        if (Config.ENABLE_GIANT_TRAMPLING.get() && living.tickCount % 4 == 0) {
            handleGiantTrampling(living);
        }

        boolean moving = living.walkDist > living.walkDistO + 0.01F
                || living.getDeltaMovement().horizontalDistanceSqr() >= 0.002D;
        if (Config.ENABLE_GIANT_STOMPING.get() && moving && living.tickCount % 5 == 0) {
            handleGiantStomping(living);
        }
    }

    /**
     * Returns a unit horizontal vector pointing into an adjacent solid wall block if the player is
     * right against a wall, even when standing still or holding ONLY Shift with no WASD keys pressed.
     */
    @Nullable
    public static Vec3 findClimbedWallNormal(Player player) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        double probe = Math.max(0.035D, 0.09D * player.getScale());
        double sumX = 0.0D;
        double sumZ = 0.0D;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            AABB shifted = box.move(dir.getStepX() * probe, 0.0D, dir.getStepZ() * probe);
            if (!level.noCollision(player, shifted)) {
                sumX += dir.getStepX();
                sumZ += dir.getStepZ();
            }
        }

        if (sumX == 0.0D && sumZ == 0.0D) {
            return null;
        }
        return new Vec3(sumX, 0.0D, sumZ).normalize();
    }

    private static boolean isWoolSleepBlock(BlockState state) {
        return state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS);
    }

    private static boolean isHidingInVegetation(Player player) {
        BlockState state = player.level().getBlockState(player.blockPosition());
        if (state.isAir()) {
            return false;
        }
        return state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.SUGAR_CANE)
                || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.CROPS);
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
        int plantY = Mth.floor(box.minY + 0.1D);
        int belowY = plantY - 1;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                pos.set(x, plantY, z);
                BlockState feetState = level.getBlockState(pos);
                if (isTrampleablePlant(feetState)) {
                    level.destroyBlock(pos, true, giant);
                }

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
            double liftY = Math.min(0.22D, Math.max(motion.y + 0.06D, 0.11D));
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    liftY,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
            if (player.tickCount % 12 == 0) {
                GulliverSounds.playPaperGlideRustle(player, true);
            }
        } else if (motion.y < -0.08D) {
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    -0.08D,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
            if (player.tickCount % 22 == 0) {
                GulliverSounds.playPaperGlideRustle(player, false);
            }
        }
    }

    private static boolean isOverHeatSource(Player player) {
        Level level = player.level();
        BlockPos.MutableBlockPos pos = player.blockPosition().mutable();
        for (int dy = 0; dy <= 8; dy++) {
            BlockState state = level.getBlockState(pos);
            // Open flames & lava only (no updraft from solid magma blocks!)
            if (state.is(Blocks.FIRE)
                    || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.LAVA)) {
                return true;
            }
            if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE))
                    && state.hasProperty(CampfireBlock.LIT)
                    && state.getValue(CampfireBlock.LIT)) {
                return true;
            }
            if (dy > 0 && state.isSolidRender(level, pos)) {
                return false;
            }
            pos.move(0, -1, 0);
        }
        return false;
    }

    private static void handleSlimeClimbing(Player player) {
        if (!Config.ENABLE_SLIME_CLIMBING.get() || !isHolding(player, Items.SLIME_BALL)) {
            return;
        }

        Vec3 wallNormal = findClimbedWallNormal(player);
        if (wallNormal == null && !player.horizontalCollision) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        if (player.isShiftKeyDown()) {
            // Holding ONLY Shift sticks firmly to the wall without needing WASD pressed,
            // while still allowing slow sideways crawling if A/D is pressed!
            double suctionX = wallNormal != null ? wallNormal.x * 0.004D : 0.0D;
            double suctionZ = wallNormal != null ? wallNormal.z * 0.004D : 0.0D;
            player.setDeltaMovement(
                    motion.x * 0.72D + suctionX,
                    0.0D,
                    motion.z * 0.72D + suctionZ
            );
            player.resetFallDistance();
            if (motion.horizontalDistanceSqr() > 0.0005D && player.tickCount % 12 == 0) {
                GulliverSounds.playTinySlimeSquish(player);
            }
        } else if (player.horizontalCollision) {
            // Actively pushing into the wall climbs steadily upward
            player.setDeltaMovement(motion.x * 0.70D, 0.036D, motion.z * 0.70D);
            player.resetFallDistance();
            if (player.tickCount % 11 == 0) {
                GulliverSounds.playTinySlimeSquish(player);
            }
        }
    }

    private static void handleLilyPadRaft(Player player) {
        if (!Config.ENABLE_LILY_PAD_RAFT.get()) {
            return;
        }

        Level level = player.level();
        boolean holdingLilyPad = isHolding(player, Items.LILY_PAD);

        if (!holdingLilyPad) {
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
        if (player.isShiftKeyDown() && (currFluid.is(FluidTags.WATER) || belowFluid.is(FluidTags.WATER))) {
            player.setSwimming(false);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(
                    motion.x * 0.68D,
                    Math.max(motion.y - 0.025D, -0.045D),
                    motion.z * 0.68D
            );
            player.resetFallDistance();
            if (player.tickCount % 16 == 0) {
                GulliverSounds.playLilyPadPaddle(player, true);
            }
            return;
        }

        double surfaceY = Double.NaN;
        if (currFluid.is(FluidTags.WATER)) {
            if (level.getFluidState(currPos.above()).is(FluidTags.WATER)) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x * 0.88D, Math.min(motion.y + 0.05D, 0.12D), motion.z * 0.88D);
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
        player.setJumping(false);

        if (player.horizontalCollision) {
            player.setDeltaMovement(motion.x, 0.16D, motion.z);
            player.resetFallDistance();
            return;
        }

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

        // Slower, calmer lily pad leaf-paddling speed (~0.052 max)
        double maxRaftSpeed = 0.052D;
        double vx = motion.x * 0.90D;
        double vz = motion.z * 0.90D;
        double speed = Math.hypot(vx, vz);
        if (speed > maxRaftSpeed) {
            double factor = maxRaftSpeed / speed;
            vx *= factor;
            vz *= factor;
        }

        player.setDeltaMovement(vx, nextY, vz);
        player.setOnGround(false);
        player.resetFallDistance();

        if (speed > 0.015D && player.tickCount % 16 == 0) {
            GulliverSounds.playLilyPadPaddle(player, false);
        }
    }

    private static boolean isHolding(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }
}

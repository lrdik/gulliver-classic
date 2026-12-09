package com.lrdik.gulliverclassic.event;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.advancement.GulliverAdvancements;
import com.lrdik.gulliverclassic.ai.HuntTinyPlayerGoal;
import com.lrdik.gulliverclassic.command.SizeCommand;
import com.lrdik.gulliverclassic.item.ModItems;
import com.lrdik.gulliverclassic.potion.ModPotions;
import com.lrdik.gulliverclassic.size.SizeManager;
import com.lrdik.gulliverclassic.sound.GulliverSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class GulliverEvents {
    private static boolean performingGiantCleave = false;
    private static boolean performingGiantMining = false;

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

    /**
     * Adds Gulliver Classic brews, potions, and rare elixirs to dungeon, mineshaft, temple, and witch loot tables.
     */
    @SubscribeEvent
    public void onLootTableLoad(LootTableLoadEvent event) {
        if (!Config.ENABLE_CHEST_LOOT.get()) {
            return;
        }

        ResourceLocation name = event.getName();
        if (!"minecraft".equals(name.getNamespace())) {
            return;
        }

        String path = name.getPath();
        boolean isDungeonChest = path.equals("chests/simple_dungeon")
                || path.equals("chests/abandoned_mineshaft")
                || path.equals("chests/desert_pyramid")
                || path.equals("chests/jungle_temple")
                || path.equals("chests/ruined_portal")
                || path.equals("chests/woodland_mansion");
        boolean isWitch = path.equals("entities/witch");

        if (!isDungeonChest && !isWitch) {
            return;
        }

        float chance = isWitch ? 0.14F : 0.35F;
        LootPool pool = LootPool.lootPool()
                .name("gulliverclassic_loot")
                .setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(ModItems.SHRINK_STEW.get()).setWeight(5))
                .add(LootItem.lootTableItem(ModItems.GROWTH_STEW.get()).setWeight(5))
                .add(LootItem.lootTableItem(Items.POTION).apply(SetPotionFunction.setPotion(ModPotions.MINIFYING)).setWeight(4))
                .add(LootItem.lootTableItem(Items.POTION).apply(SetPotionFunction.setPotion(ModPotions.EMBIGGENING)).setWeight(4))
                .add(LootItem.lootTableItem(Items.SPLASH_POTION).apply(SetPotionFunction.setPotion(ModPotions.STRONG_MINIFYING)).setWeight(2))
                .add(LootItem.lootTableItem(Items.SPLASH_POTION).apply(SetPotionFunction.setPotion(ModPotions.STRONG_EMBIGGENING)).setWeight(2))
                .add(LootItem.lootTableItem(ModItems.TINY_ELIXIR.get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.GIANT_ELIXIR.get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.EQUILIBRIUM_ELIXIR.get()).setWeight(2))
                .build();

        event.getTable().addPool(pool);
    }

    /**
     * Adds balanced Gulliver brews, Tier III extreme potions, and eternal elixirs to Wandering Trader offers.
     */
    @SubscribeEvent
    public void onWandererTrades(WandererTradesEvent event) {
        if (!Config.ENABLE_WANDERING_TRADER_DEALS.get()) {
            return;
        }

        // Generic trades: Day-1 brews & equilibrium antidote
        event.getGenericTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 4), new ItemStack(ModItems.SHRINK_STEW.get()), 4, 2, 0.05F));
        event.getGenericTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 4), new ItemStack(ModItems.GROWTH_STEW.get()), 4, 2, 0.05F));
        event.getGenericTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 6), new ItemStack(ModItems.EQUILIBRIUM_ELIXIR.get()), 3, 3, 0.05F));

        // Rare trades: Eternal Elixirs & Tier III Extreme Potions (0.125x / 8x)
        event.getRareTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 14), new ItemStack(ModItems.TINY_ELIXIR.get()), 2, 8, 0.05F));
        event.getRareTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 14), new ItemStack(ModItems.GIANT_ELIXIR.get()), 2, 8, 0.05F));
        event.getRareTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 18), PotionContents.createItemStack(Items.POTION, ModPotions.EXTREME_MINIFYING), 2, 10, 0.05F));
        event.getRareTrades().add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 18), PotionContents.createItemStack(Items.POTION, ModPotions.EXTREME_EMBIGGENING), 2, 10, 0.05F));
    }

    /**
     * Giant Sweeping Cleave: fully-charged melee attacks from giant players (>= 2.0x) cleave nearby
     * enemies around the target with wide knockback and a bass sweep effect.
     */
    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (performingGiantCleave || !Config.ENABLE_GIANT_CLEAVE.get()) {
            return;
        }

        Player player = event.getEntity();
        if (player.level().isClientSide() || !SizeManager.isGiant(player)) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity primaryTarget)) {
            return;
        }
        if (player.getAttackStrengthScale(0.5F) < 0.7F) {
            return;
        }

        double scale = SizeManager.getCurrentScale(player);
        double cleaveRadius = 1.4D + scale * 0.50D;
        double baseDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float cleaveDamage = (float) Math.max(1.5D, baseDamage * 0.55D);

        AABB area = primaryTarget.getBoundingBox().inflate(cleaveRadius, 1.0D + scale * 0.2D, cleaveRadius);
        List<LivingEntity> victims = player.level().getEntitiesOfClass(
                LivingEntity.class,
                area,
                other -> other != player
                        && other != primaryTarget
                        && other.isAlive()
                        && !player.isAlliedTo(other)
                        && !(other instanceof TamableAnimal pet && pet.isTame() && pet.isOwnedBy(player))
        );

        if (victims.isEmpty()) {
            return;
        }

        performingGiantCleave = true;
        try {
            Vec3 origin = player.position();
            for (LivingEntity victim : victims) {
                victim.hurt(player.damageSources().playerAttack(player), cleaveDamage);
                Vec3 push = victim.position().subtract(origin);
                Vec3 horiz = new Vec3(push.x, 0.0D, push.z);
                if (horiz.lengthSqr() > 0.001D) {
                    Vec3 dir = horiz.normalize();
                    double kb = 0.40D + scale * 0.07D;
                    victim.setDeltaMovement(
                            victim.getDeltaMovement().x + dir.x * kb,
                            Math.max(victim.getDeltaMovement().y, 0.24D),
                            victim.getDeltaMovement().z + dir.z * kb
                    );
                    victim.hurtMarked = true;
                }
            }

            if (player.level() instanceof ServerLevel serverLevel) {
                Vec3 look = player.getLookAngle();
                double sx = player.getX() + look.x * (1.2D * scale * 0.5D);
                double sy = player.getY() + player.getBbHeight() * 0.55D;
                double sz = player.getZ() + look.z * (1.2D * scale * 0.5D);
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, sx, sy, sz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F,
                        Mth.clamp((float) (0.72D - scale * 0.03D), 0.45F, 0.68F));
            }
            if (player instanceof ServerPlayer serverPlayer) {
                GulliverAdvancements.grant(serverPlayer, "giant_cleave", "cleaved");
            }
        } finally {
            performingGiantCleave = false;
        }
    }

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) {
            return;
        }

        SizeManager.updateEntityScale(living);

        // Optional wild scaled mobs (disabled by default in Config)
        if (Config.ENABLE_WILD_SCALED_MOBS.get()
                && !event.loadedFromDisk()
                && living instanceof Mob mob
                && !mob.getType().is(Tags.EntityTypes.BOSSES)
                && Math.abs(SizeManager.getBaseScale(mob) - 1.0D) < 0.01D) {
            double chance = Config.WILD_SCALED_MOB_CHANCE.get();
            if (chance > 0.0D && event.getLevel().random.nextDouble() < chance) {
                boolean giant = event.getLevel().random.nextBoolean();
                double newScale = giant
                        ? (event.getLevel().random.nextBoolean() ? 2.0D : 2.5D)
                        : (event.getLevel().random.nextBoolean() ? 0.5D : 0.35D);
                SizeManager.setBaseScale(mob, newScale);
                var maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
                if (maxHealth != null) {
                    double hpMult = giant ? (newScale >= 2.4D ? 1.8D : 1.45D) : 0.72D;
                    maxHealth.setBaseValue(Math.max(4.0D, maxHealth.getBaseValue() * hpMult));
                    mob.setHealth(mob.getMaxHealth());
                }
            }
        }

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
        if (!event.isWasDeath() || !Config.RESET_SIZE_ON_DEATH.get()) {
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
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        // 1) Tiny players (<= 0.5x): reject huge beds, sleep on Wool or Carpet
        if (Config.ENABLE_TINY_WOOL_SLEEP.get() && SizeManager.isTiny(player)) {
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
                        GulliverAdvancements.grant(serverPlayer, "cozy_carpet", "slept");
                    });
                }
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
            }
            return;
        }

        // 2) Giant players (>= 2.0x): reject tiny beds, sleep on a size-scaled Hay Bale mattress!
        if (Config.ENABLE_GIANT_HAY_SLEEP.get() && SizeManager.isGiant(player)) {
            double scale = SizeManager.getCurrentScale(player);
            int reqW = getGiantHayBedWidth(scale);
            int reqL = getGiantHayBedLength(scale);

            if (state.getBlock() instanceof BedBlock) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(
                            Component.translatable("message.gulliverclassic.bed_too_small", reqW, reqL),
                            true
                    );
                }
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
                return;
            }

            if (state.is(Blocks.HAY_BLOCK) && player.getMainHandItem().isEmpty() && !player.isShiftKeyDown()) {
                Vec3 bedCenter = findGiantHayBedCenter(level, pos, reqW, reqL);
                if (bedCenter == null) {
                    if (!level.isClientSide()) {
                        player.displayClientMessage(
                                Component.translatable("message.gulliverclassic.hay_bed_too_small", reqW, reqL),
                                true
                        );
                    }
                    event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                    event.setCanceled(true);
                    return;
                }

                if (player instanceof ServerPlayer serverPlayer) {
                    var result = serverPlayer.startSleepInBed(pos);
                    result.ifLeft(problem -> {
                        if (problem.getMessage() != null) {
                            serverPlayer.displayClientMessage(problem.getMessage(), true);
                        }
                    });
                    result.ifRight(unit -> {
                        serverPlayer.teleportTo(bedCenter.x, bedCenter.y, bedCenter.z);
                        GulliverAdvancements.grant(serverPlayer, "giant_hay_bed", "slept_hay");
                    });
                }
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onCanPlayerSleep(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        BlockState state = event.getState();

        boolean tinyWool = Config.ENABLE_TINY_WOOL_SLEEP.get() && SizeManager.isTiny(player) && isWoolSleepBlock(state);
        boolean giantHay = Config.ENABLE_GIANT_HAY_SLEEP.get() && SizeManager.isGiant(player) && state.is(Blocks.HAY_BLOCK);
        if (!tinyWool && !giantHay) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();

        if (!level.dimensionType().natural()) {
            event.setProblem(Player.BedSleepingProblem.NOT_POSSIBLE_HERE);
            return;
        }

        double maxDist = giantHay ? (4.0D + SizeManager.getCurrentScale(player) * 1.4D) : 3.2D;
        if (player.position().distanceToSqr(Vec3.atCenterOf(pos)) > maxDist * maxDist) {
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
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getProblem() != Player.BedSleepingProblem.NOT_POSSIBLE_HERE) {
            return;
        }

        boolean tinyEnabled = Config.ENABLE_TINY_WOOL_SLEEP.get() && SizeManager.isTiny(player);
        boolean giantEnabled = Config.ENABLE_GIANT_HAY_SLEEP.get() && SizeManager.isGiant(player);
        if (!tinyEnabled && !giantEnabled) {
            return;
        }

        player.getSleepingPos().ifPresent(pos -> {
            BlockState state = player.level().getBlockState(pos);
            boolean validCustomBed = (tinyEnabled && isWoolSleepBlock(state))
                    || (giantEnabled && state.is(Blocks.HAY_BLOCK));
            if (validCustomBed && !player.level().isDay()) {
                event.setContinueSleeping(true);
            }
        });
    }

    /**
     * Required Hay Bale mattress width for a lying giant (0.6 * scale, min 2).
     * 2x -> 2, 4x -> 3, 8x -> 5.
     */
    public static int getGiantHayBedWidth(double scale) {
        return Math.max(2, (int) Math.ceil(0.6D * scale));
    }

    /**
     * Required Hay Bale mattress length for a lying giant (1.8 * scale, min 4).
     * 2x -> 4 (2x4), 4x -> 8 (3x8), 8x -> 15 (5x15).
     */
    public static int getGiantHayBedLength(double scale) {
        return Math.max(4, (int) Math.ceil(1.8D * scale));
    }

    /**
     * Checks whether the clicked Hay Bale belongs to a solid reqW x reqL (or reqL x reqW)
     * flat mattress of Hay Bales at the same Y level, and returns the top-center sleeping position.
     */
    @Nullable
    private static Vec3 findGiantHayBedCenter(Level level, BlockPos clicked, int reqW, int reqL) {
        int r = Math.max(reqW, reqL) - 1;
        int size = 2 * r + 1;
        int[][] pref = new int[size + 1][size + 1];
        int y = clicked.getY();
        int ox = clicked.getX() - r;
        int oz = clicked.getZ() - r;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int gx = 0; gx < size; gx++) {
            for (int gz = 0; gz < size; gz++) {
                cursor.set(ox + gx, y, oz + gz);
                int isHay = level.getBlockState(cursor).is(Blocks.HAY_BLOCK) ? 1 : 0;
                pref[gx + 1][gz + 1] = isHay + pref[gx][gz + 1] + pref[gx + 1][gz] - pref[gx][gz];
            }
        }

        // Try both orientations: reqW x reqL and reqL x reqW
        Vec3 found = findMatchingRectCenter(pref, size, r, ox, y, oz, reqW, reqL);
        if (found != null) {
            return found;
        }
        return findMatchingRectCenter(pref, size, r, ox, y, oz, reqL, reqW);
    }

    @Nullable
    private static Vec3 findMatchingRectCenter(int[][] pref, int size, int r, int ox, int y, int oz, int dx, int dz) {
        int needed = dx * dz;
        int minStartX = Math.max(0, r - dx + 1);
        int maxStartX = Math.min(size - dx, r);
        int minStartZ = Math.max(0, r - dz + 1);
        int maxStartZ = Math.min(size - dz, r);

        for (int sx = minStartX; sx <= maxStartX; sx++) {
            for (int sz = minStartZ; sz <= maxStartZ; sz++) {
                int sum = pref[sx + dx][sz + dz] - pref[sx][sz + dz] - pref[sx + dx][sz] + pref[sx][sz];
                if (sum == needed) {
                    double centerX = ox + sx + dx * 0.5D;
                    double centerZ = oz + sz + dz * 0.5D;
                    return new Vec3(centerX, y + 1.02D, centerZ);
                }
            }
        }
        return null;
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSpectator()) {
            return;
        }

        if (!player.level().isClientSide() && Config.ENABLE_SIZE_METABOLISM.get() && !player.isCreative()) {
            handleSizeMetabolismTick(player);
        }

        if (!player.getAbilities().flying && SizeManager.isTiny(player)) {
            handlePaperGliding(player);
            handleSlimeClimbing(player);
            handleHoneyAndCobwebs(player);
            handleLilyPadRaft(player);
            if (Config.ENABLE_WEATHER_WIND.get()) {
                handleWeatherWind(player);
            }
            if (Config.ENABLE_SIZE_PHYSICS.get()) {
                handleTinyWaterCurrent(player);
            }
        }

        if (!player.level().isClientSide() && SizeManager.isGiant(player)) {
            handleGiantThrow(player);
        }
    }

    /**
     * Size-scaled eating: tiny players get far more nutrition from small snacks (e.g. a single berry or cookie),
     * while giants need heartier meals to fill up.
     */
    @SubscribeEvent
    public void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!Config.ENABLE_SIZE_METABOLISM.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }

        FoodProperties food = event.getItem().getFoodProperties(player);
        if (food == null || food.nutrition() <= 0) {
            return;
        }

        double scale = SizeManager.getCurrentScale(player);
        FoodData foodData = player.getFoodData();

        if (scale <= 0.501D) {
            // 0.5x -> ~1.6x, 0.25x -> ~2.5x, 0.125x -> ~4.0x food value
            double mult = Mth.clamp(Math.pow(scale, -0.66D), 1.0D, 4.0D);
            int bonusNutrition = (int) Math.round(food.nutrition() * (mult - 1.0D));
            float bonusSaturation = (float) (food.saturation() * (mult - 1.0D));
            int nextFood = Math.min(20, foodData.getFoodLevel() + bonusNutrition);
            foodData.setFoodLevel(nextFood);
            foodData.setSaturation(Math.min((float) nextFood, foodData.getSaturationLevel() + bonusSaturation));
        } else if (scale >= 1.999D) {
            // Giants get slightly less relative fullness from tiny snacks (always keeps at least +1)
            double mult = Mth.clamp(Math.pow(scale, -0.35D), 0.50D, 0.85D);
            int reduce = Math.min(food.nutrition() - 1, (int) Math.floor(food.nutrition() * (1.0D - mult)));
            if (reduce > 0) {
                int nextFood = Math.max(1, foodData.getFoodLevel() - reduce);
                foodData.setFoodLevel(nextFood);
                foodData.setSaturation(Math.min((float) nextFood, foodData.getSaturationLevel()));
            }
        }
    }

    /**
     * Thorny plants (cacti, sweet berry bushes, thorns) hurt tiny players much more,
     * while giant players barely feel berry bush prickles.
     */
    @SubscribeEvent
    public void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!Config.ENABLE_SIZE_PHYSICS.get()) {
            return;
        }

        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();
        boolean isCactus = source.is(DamageTypes.CACTUS);
        boolean isBerryBush = source.is(DamageTypes.SWEET_BERRY_BUSH);
        boolean isThorns = source.is(DamageTypes.THORNS);
        if (!isCactus && !isBerryBush && !isThorns) {
            return;
        }

        double scale = SizeManager.getCurrentScale(entity);
        if (scale <= 0.501D) {
            // 0.5x -> ~1.37x, 0.25x -> ~1.87x, 0.125x -> 2.5x thorny damage
            float mult = Mth.clamp((float) Math.pow(scale, -0.45D), 1.25F, 2.5F);
            event.setAmount(event.getAmount() * mult);
        } else if (scale >= 1.999D && isBerryBush) {
            if (scale >= 3.999D) {
                event.setCanceled(true);
            } else {
                event.setAmount(event.getAmount() * 0.35F);
            }
        }
    }

    /**
     * Tiny entities fly farther when hit; giant entities shrug off knockback.
     */
    @SubscribeEvent
    public void onLivingKnockBack(LivingKnockBackEvent event) {
        if (!Config.ENABLE_SIZE_PHYSICS.get()) {
            return;
        }

        double scale = SizeManager.getCurrentScale(event.getEntity());
        if (scale <= 0.501D) {
            float mult = Mth.clamp((float) Math.pow(scale, -0.30D), 1.15F, 1.85F);
            event.setStrength(event.getStrength() * mult);
        } else if (scale >= 1.999D) {
            float mult = Mth.clamp((float) Math.pow(scale, -0.55D), 0.20F, 0.70F);
            event.setStrength(event.getStrength() * mult);
        }
    }

    /**
     * Explosions launch tiny entities farther and barely budge giants.
     */
    @SubscribeEvent
    public void onExplosionKnockback(ExplosionKnockbackEvent event) {
        if (!Config.ENABLE_SIZE_PHYSICS.get()) {
            return;
        }
        if (!(event.getAffectedEntity() instanceof LivingEntity living)) {
            return;
        }

        double scale = SizeManager.getCurrentScale(living);
        if (scale <= 0.501D) {
            double mult = Mth.clamp(Math.pow(scale, -0.34D), 1.2D, 2.0D);
            event.setKnockbackVelocity(event.getKnockbackVelocity().scale(mult));
        } else if (scale >= 1.999D) {
            double mult = Mth.clamp(Math.pow(scale, -0.55D), 0.22D, 0.68D);
            event.setKnockbackVelocity(event.getKnockbackVelocity().scale(mult));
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
            if (player instanceof ServerPlayer serverPlayer) {
                GulliverAdvancements.grant(serverPlayer, "tiny_grapple", "grappled");
            }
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

        // Ant-physics soft landing: tiny entities take significantly reduced fall damage
        if (Config.ENABLE_SIZE_PHYSICS.get() && SizeManager.isTiny(entity)) {
            double scale = SizeManager.getCurrentScale(entity);
            if (scale <= 0.15D && event.getDistance() < 6.0F) {
                event.setDamageMultiplier(0.0F);
            } else {
                float mult = scale <= 0.15D ? 0.15F : (scale <= 0.30D ? 0.30F : 0.55F);
                event.setDamageMultiplier(event.getDamageMultiplier() * mult);
            }
            return;
        }

        if (!entity.level().isClientSide() && SizeManager.isGiant(entity) && event.getDistance() >= 1.5F) {
            triggerGiantLanding(entity, event.getDistance());
        }
    }

    /**
     * Bonus loot drops from wild giant mobs when enableWildScaledMobs is enabled.
     */
    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!Config.ENABLE_WILD_SCALED_MOBS.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (SizeManager.getBaseScale(mob) < 1.999D) {
            return;
        }

        for (var drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.isStackable() && stack.getCount() < stack.getMaxStackSize() && mob.getRandom().nextBoolean()) {
                stack.grow(1);
            }
        }
    }

    /**
     * Giant 3x3 Mining: giants at 4.0x+ holding a proper tool mine a 3x3 plane of matching blocks
     * (hold Shift to mine a single block precisely).
     */
    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (performingGiantMining || !Config.ENABLE_GIANT_3X3_MINING.get()) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isShiftKeyDown() || SizeManager.getCurrentScale(player) < 3.999D) {
            return;
        }

        ItemStack tool = player.getMainHandItem();
        BlockState originState = event.getState();
        if (tool.isEmpty() || !tool.isCorrectToolForDrops(originState)) {
            return;
        }

        Level level = player.level();
        BlockPos origin = event.getPos();
        Vec3 look = player.getLookAngle();
        boolean horizPlane = Math.abs(look.y) >= 0.65D;
        boolean zyPlane = !horizPlane && Math.abs(look.x) >= Math.abs(look.z);

        performingGiantMining = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) {
                        continue;
                    }
                    if (player.getMainHandItem().isEmpty()) {
                        return;
                    }
                    BlockPos target = horizPlane
                            ? origin.offset(a, 0, b)
                            : (zyPlane ? origin.offset(0, a, b) : origin.offset(a, b, 0));
                    BlockState state = level.getBlockState(target);
                    if (state.isAir() || state.hasBlockEntity()) {
                        continue;
                    }
                    if (state.getDestroySpeed(level, target) < 0.0F) {
                        continue;
                    }
                    if (!player.getMainHandItem().isCorrectToolForDrops(state)) {
                        continue;
                    }
                    if (player.gameMode.destroyBlock(target) && !player.isCreative()) {
                        player.causeFoodExhaustion(0.005F);
                    }
                }
            }
        } finally {
            performingGiantMining = false;
        }
    }

    /**
     * Creative players (mayFly == true) fire PlayerFlyableFallEvent instead of LivingFallEvent.
     */
    @SubscribeEvent
    public void onPlayerFlyableFall(PlayerFlyableFallEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()
                && !player.getAbilities().flying
                && SizeManager.isGiant(player)
                && event.getDistance() >= 1.5F) {
            triggerGiantLanding(player, event.getDistance());
        }
    }

    private static void triggerGiantLanding(LivingEntity entity, float fallDistance) {
        if (Config.ENABLE_GIANT_GROUND_SLAM.get()
                && entity instanceof Player giantPlayer
                && giantPlayer.isShiftKeyDown()
                && fallDistance >= 1.5F) {
            handleGiantGroundSlam(giantPlayer, fallDistance);
        } else {
            GulliverSounds.playGiantLanding(entity, fallDistance);
        }
        if (Config.ENABLE_GIANT_TRAMPLING.get() && fallDistance >= 2.0F) {
            handleGiantTrampling(entity);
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

        if (!SizeManager.isGiant(living)) {
            return;
        }

        if (Config.ENABLE_HONEY_AND_COBWEBS.get() && living.tickCount % 3 == 0) {
            handleGiantCobwebBreak(living);
        }

        if (!living.onGround()) {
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

    private static void handleGiantGroundSlam(Player giant, float fallDistance) {
        double scale = SizeManager.getCurrentScale(giant);
        double radius = 2.5D + scale * 0.75D;
        float maxDamage = Mth.clamp((float) (scale * 1.4D + fallDistance * 0.65D), 3.0F, 18.0F);

        GulliverSounds.playGiantGroundSlam(giant, radius);
        if (giant instanceof ServerPlayer serverPlayer) {
            GulliverAdvancements.grant(serverPlayer, "titan_slam", "slam");
        }

        AABB area = giant.getBoundingBox().inflate(radius, 2.0D, radius);
        List<LivingEntity> targets = giant.level().getEntitiesOfClass(
                LivingEntity.class,
                area,
                other -> other != giant
                        && other.isAlive()
                        && !giant.isPassengerOfSameVehicle(other)
        );

        Vec3 origin = giant.position();
        for (LivingEntity target : targets) {
            double dist = Math.sqrt(target.distanceToSqr(origin));
            if (dist > radius) {
                continue;
            }
            double falloff = Math.max(0.35D, 1.0D - (dist / radius));
            // Smaller targets get launched harder than fellow giants
            double sizeRatio = Mth.clamp(scale / Math.max(0.25D, SizeManager.getCurrentScale(target)), 0.4D, 2.2D);

            target.hurt(giant.damageSources().playerAttack(giant), (float) (maxDamage * falloff));

            Vec3 push = target.position().subtract(origin);
            Vec3 horiz = new Vec3(push.x, 0.0D, push.z);
            Vec3 dir = horiz.lengthSqr() > 0.001D ? horiz.normalize() : Vec3.ZERO;
            double knockHoriz = (0.55D + scale * 0.09D) * falloff * Math.min(1.5D, sizeRatio);
            double knockUp = (0.36D + 0.28D * falloff) * Math.min(1.6D, sizeRatio);

            target.setDeltaMovement(
                    target.getDeltaMovement().x + dir.x * knockHoriz,
                    Math.max(target.getDeltaMovement().y, knockUp),
                    target.getDeltaMovement().z + dir.z * knockHoriz
            );
            target.hurtMarked = true;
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
            if (player instanceof ServerPlayer serverPlayer) {
                GulliverAdvancements.grant(serverPlayer, "paper_pilot", "updraft");
            }
            if (player.tickCount % 30 == 0) {
                GulliverSounds.playPaperGlideRustle(player, true);
            }
        } else if (motion.y < -0.08D) {
            player.setDeltaMovement(
                    motion.x + look.x * horizontalBoost,
                    -0.08D,
                    motion.z + look.z * horizontalBoost
            );
            player.resetFallDistance();
            if (player.tickCount % 40 == 0) {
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
        if (player.level().isClientSide() || !Config.ENABLE_SLIME_CLIMBING.get() || !isHolding(player, Items.SLIME_BALL)) {
            return;
        }
        if (findClimbedWallNormal(player) == null) {
            return;
        }
        if (!player.onGround()) {
            player.resetFallDistance();
        }
        if (player instanceof ServerPlayer serverPlayer && !player.onGround() && player.getY() > player.yo + 0.01D) {
            GulliverAdvancements.grant(serverPlayer, "slime_climber", "climbed");
        }
    }

    /**
     * Called directly from LivingEntityMixin.travel() BEFORE vanilla's camera-rotated moveRelative() and gravity.
     * Performs 100% pure W/A/D/S/Shift movement strictly along the wall plane, completely independent of camera yaw/pitch.
     *
     * @return true if custom wall-climbing movement was performed (cancelling vanilla travel), false to fall back to vanilla.
     */
    public static boolean tryPerformWallClimbTravel(Player player, Vec3 travelVector, boolean jumping) {
        if (!player.level().isClientSide()) {
            return false;
        }
        if (player.isSpectator()
                || player.getAbilities().flying
                || player.isInWater()
                || player.isInLava()
                || !SizeManager.isTiny(player)) {
            return false;
        }

        boolean slime = Config.ENABLE_SLIME_CLIMBING.get() && isHolding(player, Items.SLIME_BALL);
        boolean honey = !slime && Config.ENABLE_HONEY_AND_COBWEBS.get() && isTouchingHoneyBlock(player);
        if (!slime && !honey) {
            return false;
        }

        Vec3 wallNormal = findClimbedWallNormal(player);
        if (wallNormal == null) {
            return false;
        }

        double nx = wallNormal.x;
        double nz = wallNormal.z;
        // Left direction when facing the wall (normal points into wall): (nz, 0, -nx)
        double leftX = nz;
        double leftZ = -nx;

        double strafe = travelVector.x;  // +1 = A (left), -1 = D (right)
        double forward = travelVector.z; // +1 = W (up),   -1 = S (detach)

        double climbUpSpeed = honey ? 0.044D : 0.038D;
        double climbDownSpeed = honey ? 0.040D : 0.036D;
        double lateralSpeed = 0.044D;

        if (player.onGround()) {
            // Grab onto the wall off the ground only when pressing W into the wall
            if (forward > 0.05D && player.horizontalCollision) {
                double vx = leftX * (strafe * lateralSpeed) + nx * 0.008D;
                double vz = leftZ * (strafe * lateralSpeed) + nz * 0.008D;
                player.setDeltaMovement(vx, climbUpSpeed, vz);
                player.move(MoverType.SELF, player.getDeltaMovement());
                player.resetFallDistance();
                playWallClimbSound(player, honey, false);
                return true;
            }
            return false;
        }

        // Pressing Space -> crisp wall-jump away from the wall
        if (jumping) {
            player.setDeltaMovement(-nx * 0.14D, 0.28D, -nz * 0.14D);
            return false;
        }

        // Pressing S -> detach cleanly away from the wall
        if (forward < -0.05D) {
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(-nx * 0.06D, Math.min(m.y, 0.0D), -nz * 0.06D);
            return false;
        }

        double vx = leftX * (strafe * lateralSpeed) + nx * 0.006D;
        double vz = leftZ * (strafe * lateralSpeed) + nz * 0.006D;
        double vy;

        if (player.isShiftKeyDown()) {
            // Cling firmly at exact Y height while A/D crawls strictly left/right along the wall
            vy = 0.0D;
        } else if (forward > 0.05D) {
            // W -> climb straight UP (with optional A/D sideways)
            vy = climbUpSpeed;
        } else {
            // Neither W nor Shift -> smooth ladder-like slow descent (with optional A/D sideways)
            vy = -climbDownSpeed;
        }

        player.setDeltaMovement(vx, vy, vz);
        player.move(MoverType.SELF, player.getDeltaMovement());
        player.resetFallDistance();

        if (!player.isShiftKeyDown() || Math.abs(strafe) > 0.05D) {
            playWallClimbSound(player, honey, !player.isShiftKeyDown() && forward <= 0.05D);
        }
        return true;
    }

    private static void playWallClimbSound(Player player, boolean honeySound, boolean descending) {
        int interval = descending ? 15 : 12;
        if (player.tickCount % interval != 0) {
            return;
        }
        if (honeySound) {
            if (Config.ENABLE_SIZE_SOUNDS.get()) {
                player.level().playLocalSound(
                        player.getX(), player.getY(), player.getZ(),
                        SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS,
                        descending ? 0.20F : 0.25F,
                        descending ? 1.45F : 1.55F,
                        false
                );
            }
        } else {
            GulliverSounds.playTinySlimeSquish(player);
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

        if (player instanceof ServerPlayer serverPlayer) {
            GulliverAdvancements.grant(serverPlayer, "lily_sailor", "sailed");
        }

        if (speed > 0.015D && player.tickCount % 16 == 0) {
            GulliverSounds.playLilyPadPaddle(player, false);
        }
    }

    private static void handleSizeMetabolismTick(Player player) {
        double scale = SizeManager.getCurrentScale(player);
        FoodData foodData = player.getFoodData();

        if (scale <= 0.501D) {
            // Tiny players burn much less hunger while moving and exploring
            if (player.tickCount % 10 == 0 && foodData.getExhaustionLevel() > 0.05F) {
                float keepRatio = scale <= 0.251D ? 0.42F : 0.60F;
                foodData.setExhaustion(foodData.getExhaustionLevel() * keepRatio);
            }
        } else if (scale >= 1.999D) {
            // Sprinting as a colossus burns extra energy
            if (player.isSprinting() && player.walkDist > player.walkDistO + 0.01F) {
                foodData.addExhaustion(0.009F * (float) (scale / 2.0D));
            }
        }
    }

    private static void handleTinyWaterCurrent(Player player) {
        if (!player.isInWater()) {
            return;
        }
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.is(FluidTags.WATER)) {
            return;
        }
        Vec3 flow = fluid.getFlow(level, pos);
        if (flow.lengthSqr() > 0.001D) {
            double scale = SizeManager.getCurrentScale(player);
            double pushStrength = Mth.clamp(0.025D / Math.max(0.125D, scale) * 0.22D, 0.015D, 0.050D);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(
                    motion.x + flow.x * pushStrength,
                    motion.y,
                    motion.z + flow.z * pushStrength
            );
        }
    }

    /**
     * Tiny honey climbing (without needing a slimeball) & extra sticky cobwebs.
     * Note: HoneyBlock has a 1-pixel inset collision box (1..15), so tiny players stand INSIDE
     * the HoneyBlock's BlockPos when touching its side — checking an expanded AABB catches it reliably!
     */
    private static void handleHoneyAndCobwebs(Player player) {
        if (!Config.ENABLE_HONEY_AND_COBWEBS.get()) {
            return;
        }

        Level level = player.level();

        // Extra sticky cobwebs for tiny players
        if (level.getBlockState(player.blockPosition()).is(Blocks.COBWEB)) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * 0.55D, Math.min(motion.y, 0.02D), motion.z * 0.55D);
        }

        // Skip honey climbing if already climbing with slimeball
        if (isHolding(player, Items.SLIME_BALL)) {
            return;
        }

        if (level.isClientSide() || !isTouchingHoneyBlock(player)) {
            return;
        }

        if (!player.onGround()) {
            player.resetFallDistance();
        }
        if (player instanceof ServerPlayer serverPlayer && !player.onGround() && player.getY() > player.yo + 0.01D) {
            GulliverAdvancements.grant(serverPlayer, "honey_hands", "climbed_honey");
        }
    }

    public static boolean isTouchingHoneyBlock(Player player) {
        Level level = player.level();
        AABB box = player.getBoundingBox().inflate(0.08D, 0.0D, 0.08D);
        BlockPos minPos = BlockPos.containing(box.minX, box.minY + 0.01D, box.minZ);
        BlockPos maxPos = BlockPos.containing(box.maxX, box.maxY - 0.01D, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(minPos, maxPos)) {
            if (level.getBlockState(pos).is(Blocks.HONEY_BLOCK)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Giants tear straight through cobwebs inside their bounding box without getting stuck.
     */
    private static void handleGiantCobwebBreak(LivingEntity giant) {
        Level level = giant.level();
        if (!(giant instanceof Player) && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        AABB box = giant.getBoundingBox().inflate(0.05D);
        BlockPos minPos = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos maxPos = BlockPos.containing(box.maxX, box.maxY, box.maxZ);

        boolean brokeAny = false;
        for (BlockPos pos : BlockPos.betweenClosed(minPos, maxPos)) {
            if (level.getBlockState(pos).is(Blocks.COBWEB)) {
                if (level.destroyBlock(pos, true, giant)) {
                    brokeAny = true;
                }
            }
        }
        if (brokeAny && giant instanceof ServerPlayer serverPlayer) {
            GulliverAdvancements.grant(serverPlayer, "web_breaker", "broke_web");
        }
    }

    /**
     * Rain, snow, and thunderstorms create drifting wind gusts under open sky that carry tiny players
     * (especially strongly while gliding on a Paper parachute!). Holding Shift on ground braces against wind.
     */
    private static void handleWeatherWind(Player player) {
        Level level = player.level();
        if (!level.isRaining() || player.isInWater()) {
            return;
        }
        if (!level.canSeeSky(player.blockPosition())) {
            return;
        }
        if (player.onGround() && player.isShiftKeyDown()) {
            return;
        }

        double scale = SizeManager.getCurrentScale(player);
        double windAngle = (level.getGameTime() / 2400.0D) * (Math.PI * 2.0D);
        double gust = 0.55D + 0.45D * Math.sin(level.getGameTime() * 0.045D);
        double stormMult = level.isThundering() ? 1.65D : 1.0D;
        double tinyMult = Mth.clamp(0.5D / Math.max(0.125D, scale), 1.0D, 2.2D);

        boolean glidingPaper = !player.onGround() && Config.ENABLE_PAPER_GLIDING.get() && isHolding(player, Items.PAPER);
        double modeMult = glidingPaper ? 3.2D : (player.onGround() ? 0.45D : 1.1D);

        double push = 0.0045D * gust * stormMult * tinyMult * modeMult;
        double wx = Math.cos(windAngle) * push;
        double wz = Math.sin(windAngle) * push;

        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x + wx, motion.y, motion.z + wz);

        if (glidingPaper && player instanceof ServerPlayer serverPlayer) {
            GulliverAdvancements.grant(serverPlayer, "storm_rider", "wind_glided");
        }
    }

    private static boolean isHolding(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }
}

package com.lrdik.gulliverclassic.size;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.advancement.GulliverAdvancements;
import com.lrdik.gulliverclassic.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

public final class SizeManager {
    private static final ResourceLocation SCALE_MOD = GulliverClassic.id("scale");
    private static final ResourceLocation STEP_HEIGHT_MOD = GulliverClassic.id("step_height");
    private static final ResourceLocation BLOCK_REACH_MOD = GulliverClassic.id("block_reach");
    private static final ResourceLocation ENTITY_REACH_MOD = GulliverClassic.id("entity_reach");
    private static final ResourceLocation MOVE_SPEED_MOD = GulliverClassic.id("move_speed");
    private static final ResourceLocation JUMP_STRENGTH_MOD = GulliverClassic.id("jump_strength");
    private static final ResourceLocation SAFE_FALL_MOD = GulliverClassic.id("safe_fall");
    private static final ResourceLocation ATTACK_DAMAGE_MOD = GulliverClassic.id("attack_damage");
    private static final ResourceLocation ATTACK_KNOCKBACK_MOD = GulliverClassic.id("attack_knockback");
    private static final ResourceLocation KNOCKBACK_RESISTANCE_MOD = GulliverClassic.id("knockback_resistance");
    private static final ResourceLocation MINING_SPEED_MOD = GulliverClassic.id("mining_speed");

    private static final double EPSILON = 0.002D;
    // Log-space step per tick (~12% per tick -> ~0.8s smooth transition for 4x change)
    private static final double LOG_STEP_RATE = 0.14D;

    private SizeManager() {
    }

    public static double clampScale(double scale) {
        return Mth.clamp(scale, Config.MIN_SCALE.get(), Config.MAX_SCALE.get());
    }

    public static double getBaseScale(LivingEntity entity) {
        if (!entity.hasData(ModAttachments.BASE_SCALE)) {
            return 1.0D;
        }
        return entity.getData(ModAttachments.BASE_SCALE);
    }

    public static void setBaseScale(LivingEntity entity, double scale) {
        double clamped = clampScale(scale);
        entity.setData(ModAttachments.BASE_SCALE, clamped);
        if (!Config.SMOOTH_SIZE_TRANSITIONS.get()) {
            applyScaleAttributes(entity, computeTargetScale(entity));
        } else {
            tickEntityScale(entity);
        }
    }

    public static void resetBaseScale(LivingEntity entity) {
        setBaseScale(entity, 1.0D);
    }

    public static double getCurrentScale(LivingEntity entity) {
        AttributeInstance instance = entity.getAttribute(Attributes.SCALE);
        return instance != null ? instance.getValue() : 1.0D;
    }

    public static boolean isTiny(LivingEntity entity) {
        return getCurrentScale(entity) <= 0.501D;
    }

    public static boolean isGiant(LivingEntity entity) {
        return getCurrentScale(entity) >= 1.999D;
    }

    public static double computeTargetScale(LivingEntity entity) {
        double targetScale = getBaseScale(entity);

        MobEffectInstance embiggen = entity.getEffect(ModEffects.EMBIGGENING);
        if (embiggen != null) {
            // Level I -> 2x, Level II -> 4x, Level III -> 8x
            targetScale *= Math.pow(2.0D, embiggen.getAmplifier() + 1);
        }

        MobEffectInstance minify = entity.getEffect(ModEffects.MINIFYING);
        if (minify != null) {
            // Level I -> 0.5x, Level II -> 0.25x, Level III -> 0.125x
            targetScale /= Math.pow(2.0D, minify.getAmplifier() + 1);
        }

        return clampScale(targetScale);
    }

    /**
     * Smoothly steps the entity's current scale toward its target scale each tick.
     * Uses a fast path so untouched default-sized entities have negligible overhead.
     */
    public static void tickEntityScale(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }

        double currentScale = getCurrentScale(entity);
        boolean hasCustomBase = entity.hasData(ModAttachments.BASE_SCALE);
        boolean hasSizeEffect = entity.hasEffect(ModEffects.EMBIGGENING) || entity.hasEffect(ModEffects.MINIFYING);

        // Fast path: untouched 1.0x entity with no size effects
        if (!hasCustomBase && !hasSizeEffect && Math.abs(currentScale - 1.0D) < EPSILON) {
            return;
        }

        double targetScale = computeTargetScale(entity);
        if (Math.abs(targetScale - currentScale) < EPSILON) {
            return;
        }

        double nextScale;
        if (!Config.SMOOTH_SIZE_TRANSITIONS.get()) {
            nextScale = targetScale;
        } else {
            double logCurrent = Math.log(Math.max(0.01D, currentScale));
            double logTarget = Math.log(Math.max(0.01D, targetScale));
            double diff = logTarget - logCurrent;
            if (Math.abs(diff) <= 0.025D) {
                nextScale = targetScale;
            } else {
                double step = diff * LOG_STEP_RATE;
                // Ensure minimum perceptible progress so it never stalls
                double minStep = Math.copySign(Math.min(Math.abs(diff), 0.015D), diff);
                if (Math.abs(step) < Math.abs(minStep)) {
                    step = minStep;
                }
                nextScale = Math.exp(logCurrent + step);
            }
        }

        double clampedNext = clampScale(nextScale);

        // Anti-suffocation: pause growth if growing right now would push the entity into solid ceiling/walls
        if (Config.ENABLE_ANTI_SUFFOCATION.get()
                && clampedNext > currentScale + EPSILON
                && !canGrowSafely(entity, currentScale, clampedNext)) {
            if (entity instanceof ServerPlayer player && player.tickCount % 40 == 0) {
                player.displayClientMessage(Component.translatable("message.gulliverclassic.no_room_to_grow"), true);
            }
            return;
        }

        applyScaleAttributes(entity, clampedNext);
    }

    private static boolean canGrowSafely(LivingEntity entity, double currentScale, double nextScale) {
        if (entity.noPhysics) {
            return true;
        }
        float ratio = (float) (nextScale / Math.max(0.01D, currentScale));
        EntityDimensions nextDims = entity.getDimensions(entity.getPose()).scale(ratio);
        AABB nextBox = nextDims.makeBoundingBox(entity.position()).deflate(0.015D);
        return entity.level().noCollision(entity, nextBox);
    }

    /**
     * Immediately snaps entity attributes to its target scale (used on join/respawn).
     */
    public static void updateEntityScale(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        applyScaleAttributes(entity, computeTargetScale(entity));
    }

    /**
     * Applies all proportional vanilla attribute modifiers for the given scale.
     */
    public static void applyScaleAttributes(LivingEntity entity, double targetScale) {
        if (entity.level().isClientSide()) {
            return;
        }

        double previousScale = getCurrentScale(entity);

        if (Math.abs(targetScale - 1.0D) < EPSILON) {
            clearModifiers(entity);
            if (Math.abs(previousScale - 1.0D) >= EPSILON) {
                entity.refreshDimensions();
            }
            return;
        }

        // Direct scale multiplier: (targetScale - 1.0) with ADD_MULTIPLIED_TOTAL gives exact targetScale
        applyModifier(entity, Attributes.SCALE, SCALE_MOD, targetScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Step height scales linearly so giants can walk over full blocks and tiny entities feel small
        double stepMultiplier = Math.max(0.25D, targetScale) - 1.0D;
        applyModifier(entity, Attributes.STEP_HEIGHT, STEP_HEIGHT_MOD, stepMultiplier, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Interaction reach scales gently with size (with a usable floor for tiny players)
        double reachScale = targetScale >= 1.0D
                ? 1.0D + (targetScale - 1.0D) * 0.55D
                : Math.max(0.55D, Math.pow(targetScale, 0.35D));
        applyModifier(entity, Attributes.BLOCK_INTERACTION_RANGE, BLOCK_REACH_MOD, reachScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        applyModifier(entity, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_MOD, reachScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Movement speed uses a square-root-like curve so tiny isn't painfully slow and giant stays controllable
        double speedScale = targetScale >= 1.0D
                ? Math.pow(targetScale, 0.32D)
                : Math.max(0.55D, Math.pow(targetScale, 0.28D));
        applyModifier(entity, Attributes.MOVEMENT_SPEED, MOVE_SPEED_MOD, speedScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Jump strength scales modestly
        double jumpScale = targetScale >= 1.0D
                ? Math.pow(targetScale, 0.35D)
                : Math.max(0.65D, Math.pow(targetScale, 0.22D));
        applyModifier(entity, Attributes.JUMP_STRENGTH, JUMP_STRENGTH_MOD, jumpScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Safe fall distance: giants fall farther safely, tiny players also resist small drops (classic Gulliver feel)
        double safeFallBonus = targetScale >= 1.0D
                ? (targetScale - 1.0D) * 2.5D
                : (1.0D - targetScale) * 2.0D;
        applyModifier(entity, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_MOD, safeFallBonus, AttributeModifier.Operation.ADD_VALUE);

        // Attack damage & knockback scale with size
        double damageScale = targetScale >= 1.0D
                ? Math.pow(targetScale, 0.65D)
                : Math.max(0.35D, Math.pow(targetScale, 0.5D));
        applyModifier(entity, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_MOD, damageScale - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        if (targetScale > 1.0D) {
            double knockbackBonus = (targetScale - 1.0D) * 0.45D;
            applyModifier(entity, Attributes.ATTACK_KNOCKBACK, ATTACK_KNOCKBACK_MOD, knockbackBonus, AttributeModifier.Operation.ADD_VALUE);

            if (Config.ENABLE_SIZE_PHYSICS.get()) {
                double kbResist = Math.min(0.85D, (targetScale - 1.0D) * 0.14D);
                applyModifier(entity, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE_MOD, kbResist, AttributeModifier.Operation.ADD_VALUE);
            } else {
                removeModifier(entity, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE_MOD);
            }
        } else {
            removeModifier(entity, Attributes.ATTACK_KNOCKBACK, ATTACK_KNOCKBACK_MOD);
            removeModifier(entity, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE_MOD);
        }

        // Soft-balanced block mining speed: giants +20%..+60%, tiny players -14%..-40%
        if (Config.ENABLE_SIZE_MINING_SPEED.get()) {
            double log2 = Math.log(targetScale) / Math.log(2.0D);
            double miningMod = targetScale > 1.0D
                    ? Math.min(0.60D, log2 * 0.20D)
                    : Math.max(-0.40D, log2 * 0.135D);
            applyModifier(entity, Attributes.BLOCK_BREAK_SPEED, MINING_SPEED_MOD, miningMod, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        } else {
            removeModifier(entity, Attributes.BLOCK_BREAK_SPEED, MINING_SPEED_MOD);
        }

        if (entity instanceof ServerPlayer serverPlayer && Math.abs(targetScale - 1.0D) >= 0.1D) {
            GulliverAdvancements.grant(serverPlayer, "root", "changed_size");
            if (targetScale <= 0.13D || targetScale >= 7.9D) {
                GulliverAdvancements.grant(serverPlayer, "extreme_size", "reached_extreme");
            }
        }

        if (Math.abs(previousScale - targetScale) >= EPSILON) {
            entity.refreshDimensions();
        }
    }

    public static void clearModifiers(LivingEntity entity) {
        removeModifier(entity, Attributes.SCALE, SCALE_MOD);
        removeModifier(entity, Attributes.STEP_HEIGHT, STEP_HEIGHT_MOD);
        removeModifier(entity, Attributes.BLOCK_INTERACTION_RANGE, BLOCK_REACH_MOD);
        removeModifier(entity, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_MOD);
        removeModifier(entity, Attributes.MOVEMENT_SPEED, MOVE_SPEED_MOD);
        removeModifier(entity, Attributes.JUMP_STRENGTH, JUMP_STRENGTH_MOD);
        removeModifier(entity, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_MOD);
        removeModifier(entity, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_MOD);
        removeModifier(entity, Attributes.ATTACK_KNOCKBACK, ATTACK_KNOCKBACK_MOD);
        removeModifier(entity, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE_MOD);
        removeModifier(entity, Attributes.BLOCK_BREAK_SPEED, MINING_SPEED_MOD);
    }

    private static void applyModifier(
            LivingEntity entity,
            Holder<Attribute> attribute,
            ResourceLocation id,
            double amount,
            AttributeModifier.Operation operation
    ) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    private static void removeModifier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }
}

package com.lrdik.gulliverclassic.size;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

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

    private static final double EPSILON = 0.001D;

    private SizeManager() {
    }

    public static double clampScale(double scale) {
        return Mth.clamp(scale, Config.MIN_SCALE.get(), Config.MAX_SCALE.get());
    }

    public static double getBaseScale(LivingEntity entity) {
        return entity.getData(ModAttachments.BASE_SCALE);
    }

    public static void setBaseScale(LivingEntity entity, double scale) {
        double clamped = clampScale(scale);
        entity.setData(ModAttachments.BASE_SCALE, clamped);
        updateEntityScale(entity);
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
     * Lightweight guard called periodically on server entities so scale never drifts
     * out of sync with active effects (e.g. after milk, /effect clear, or mod interactions).
     */
    public static void ensureSynced(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        double expected = computeTargetScale(entity);
        double actual = getCurrentScale(entity);
        if (Math.abs(expected - actual) > EPSILON) {
            updateEntityScale(entity);
        }
    }

    /**
     * Computes target scale from persistent base scale + active Embiggening / Minifying effects
     * and applies all proportional vanilla attribute modifiers.
     */
    public static void updateEntityScale(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }

        double previousScale = getCurrentScale(entity);
        double targetScale = computeTargetScale(entity);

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
        } else {
            removeModifier(entity, Attributes.ATTACK_KNOCKBACK, ATTACK_KNOCKBACK_MOD);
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

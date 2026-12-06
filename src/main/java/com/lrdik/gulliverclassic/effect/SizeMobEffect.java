package com.lrdik.gulliverclassic.effect;

import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class SizeMobEffect extends MobEffect {
    public SizeMobEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        super.onEffectStarted(entity, amplifier);
        if (entity.level().isClientSide()) {
            return;
        }

        // Embiggening and Minifying cancel each other out (classic Gulliver behavior)
        if (this == ModEffects.EMBIGGENING.get() && entity.hasEffect(ModEffects.MINIFYING)) {
            entity.removeEffect(ModEffects.MINIFYING);
        } else if (this == ModEffects.MINIFYING.get() && entity.hasEffect(ModEffects.EMBIGGENING)) {
            entity.removeEffect(ModEffects.EMBIGGENING);
        }

        SizeManager.updateEntityScale(entity);
    }
}

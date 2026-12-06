package com.lrdik.gulliverclassic.effect;

import com.lrdik.gulliverclassic.GulliverClassic;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, GulliverClassic.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> EMBIGGENING = MOB_EFFECTS.register(
            "embiggening",
            () -> new SizeMobEffect(MobEffectCategory.NEUTRAL, 0xD94B3D)
    );

    public static final DeferredHolder<MobEffect, MobEffect> MINIFYING = MOB_EFFECTS.register(
            "minifying",
            () -> new SizeMobEffect(MobEffectCategory.NEUTRAL, 0x4DA6FF)
    );

    private ModEffects() {
    }
}

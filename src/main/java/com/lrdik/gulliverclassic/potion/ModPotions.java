package com.lrdik.gulliverclassic.potion;

import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.effect.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, GulliverClassic.MODID);

    // Embiggening: Level I (2x) 3:00, Long 8:00, Strong II (4x) 1:30, Extreme III (8x) 1:00
    public static final DeferredHolder<Potion, Potion> EMBIGGENING = POTIONS.register(
            "embiggening",
            () -> new Potion("embiggening", new MobEffectInstance(ModEffects.EMBIGGENING, 3600, 0))
    );

    public static final DeferredHolder<Potion, Potion> LONG_EMBIGGENING = POTIONS.register(
            "long_embiggening",
            () -> new Potion("embiggening", new MobEffectInstance(ModEffects.EMBIGGENING, 9600, 0))
    );

    public static final DeferredHolder<Potion, Potion> STRONG_EMBIGGENING = POTIONS.register(
            "strong_embiggening",
            () -> new Potion("embiggening", new MobEffectInstance(ModEffects.EMBIGGENING, 1800, 1))
    );

    public static final DeferredHolder<Potion, Potion> EXTREME_EMBIGGENING = POTIONS.register(
            "extreme_embiggening",
            () -> new Potion("embiggening", new MobEffectInstance(ModEffects.EMBIGGENING, 1200, 2))
    );

    // Minifying: Level I (0.5x) 3:00, Long 8:00, Strong II (0.25x) 1:30, Extreme III (0.125x) 1:00
    public static final DeferredHolder<Potion, Potion> MINIFYING = POTIONS.register(
            "minifying",
            () -> new Potion("minifying", new MobEffectInstance(ModEffects.MINIFYING, 3600, 0))
    );

    public static final DeferredHolder<Potion, Potion> LONG_MINIFYING = POTIONS.register(
            "long_minifying",
            () -> new Potion("minifying", new MobEffectInstance(ModEffects.MINIFYING, 9600, 0))
    );

    public static final DeferredHolder<Potion, Potion> STRONG_MINIFYING = POTIONS.register(
            "strong_minifying",
            () -> new Potion("minifying", new MobEffectInstance(ModEffects.MINIFYING, 1800, 1))
    );

    public static final DeferredHolder<Potion, Potion> EXTREME_MINIFYING = POTIONS.register(
            "extreme_minifying",
            () -> new Potion("minifying", new MobEffectInstance(ModEffects.MINIFYING, 1200, 2))
    );

    public static List<DeferredHolder<Potion, Potion>> allPotions() {
        return List.of(
                EMBIGGENING, LONG_EMBIGGENING, STRONG_EMBIGGENING, EXTREME_EMBIGGENING,
                MINIFYING, LONG_MINIFYING, STRONG_MINIFYING, EXTREME_MINIFYING
        );
    }

    private ModPotions() {
    }

    public static void registerBrewingRecipes(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();

        // Classic Gulliver recipes: Red Mushroom -> Grow, Brown Mushroom -> Shrink
        builder.addMix(Potions.AWKWARD, Items.RED_MUSHROOM, EMBIGGENING);
        builder.addMix(EMBIGGENING, Items.REDSTONE, LONG_EMBIGGENING);
        builder.addMix(EMBIGGENING, Items.GLOWSTONE_DUST, STRONG_EMBIGGENING);
        builder.addMix(STRONG_EMBIGGENING, Items.MAGMA_CREAM, EXTREME_EMBIGGENING);

        builder.addMix(Potions.AWKWARD, Items.BROWN_MUSHROOM, MINIFYING);
        builder.addMix(MINIFYING, Items.REDSTONE, LONG_MINIFYING);
        builder.addMix(MINIFYING, Items.GLOWSTONE_DUST, STRONG_MINIFYING);
        builder.addMix(STRONG_MINIFYING, Items.PHANTOM_MEMBRANE, EXTREME_MINIFYING);
    }
}

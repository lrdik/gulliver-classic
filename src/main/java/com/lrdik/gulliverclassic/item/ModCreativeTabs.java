package com.lrdik.gulliverclassic.item;

import com.lrdik.gulliverclassic.GulliverClassic;
import com.lrdik.gulliverclassic.potion.ModPotions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GulliverClassic.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GULLIVER_TAB = CREATIVE_MODE_TABS.register(
            "gulliver_classic",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.gulliverclassic"))
                    .icon(() -> PotionContents.createItemStack(Items.POTION, ModPotions.EMBIGGENING))
                    .displayItems((parameters, output) -> {
                        // Early-game Day-1 brews, Permanent Size Elixirs & Gulliver's Wand
                        output.accept(ModItems.GULLIVER_WAND.get());
                        output.accept(ModItems.GROWTH_STEW.get());
                        output.accept(ModItems.SHRINK_STEW.get());
                        output.accept(ModItems.GIANT_ELIXIR.get());
                        output.accept(ModItems.TINY_ELIXIR.get());
                        output.accept(ModItems.EQUILIBRIUM_ELIXIR.get());

                        for (DeferredHolder<Potion, Potion> potion : ModPotions.allPotions()) {
                            output.accept(PotionContents.createItemStack(Items.POTION, potion));
                        }
                        for (DeferredHolder<Potion, Potion> potion : ModPotions.allPotions()) {
                            output.accept(PotionContents.createItemStack(Items.SPLASH_POTION, potion));
                        }
                        for (DeferredHolder<Potion, Potion> potion : ModPotions.allPotions()) {
                            output.accept(PotionContents.createItemStack(Items.LINGERING_POTION, potion));
                        }
                        for (DeferredHolder<Potion, Potion> potion : ModPotions.allPotions()) {
                            output.accept(PotionContents.createItemStack(Items.TIPPED_ARROW, potion));
                        }

                        // Classic Gulliver tiny-explorer utility items for quick access
                        output.accept(new ItemStack(Items.PAPER));
                        output.accept(new ItemStack(Items.SLIME_BALL));
                        output.accept(new ItemStack(Items.LILY_PAD));
                        output.accept(new ItemStack(Items.FISHING_ROD));
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }
}

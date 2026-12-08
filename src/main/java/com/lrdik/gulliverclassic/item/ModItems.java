package com.lrdik.gulliverclassic.item;

import com.lrdik.gulliverclassic.GulliverClassic;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GulliverClassic.MODID);

    public static final DeferredItem<SizeConsumableItem> GROWTH_STEW = ITEMS.register(
            "growth_stew",
            () -> new SizeConsumableItem(
                    SizeConsumableItem.Kind.GROWTH_STEW,
                    new Item.Properties().stacksTo(16)
            )
    );

    public static final DeferredItem<SizeConsumableItem> SHRINK_STEW = ITEMS.register(
            "shrink_stew",
            () -> new SizeConsumableItem(
                    SizeConsumableItem.Kind.SHRINK_STEW,
                    new Item.Properties().stacksTo(16)
            )
    );

    public static final DeferredItem<SizeConsumableItem> GIANT_ELIXIR = ITEMS.register(
            "giant_elixir",
            () -> new SizeConsumableItem(
                    SizeConsumableItem.Kind.GIANT_ELIXIR,
                    new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
            )
    );

    public static final DeferredItem<SizeConsumableItem> TINY_ELIXIR = ITEMS.register(
            "tiny_elixir",
            () -> new SizeConsumableItem(
                    SizeConsumableItem.Kind.TINY_ELIXIR,
                    new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
            )
    );

    public static final DeferredItem<SizeConsumableItem> EQUILIBRIUM_ELIXIR = ITEMS.register(
            "equilibrium_elixir",
            () -> new SizeConsumableItem(
                    SizeConsumableItem.Kind.EQUILIBRIUM_ELIXIR,
                    new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
            )
    );

    public static final DeferredItem<GulliverWandItem> GULLIVER_WAND = ITEMS.register(
            "gulliver_wand",
            () -> new GulliverWandItem(
                    new Item.Properties().durability(24).rarity(Rarity.RARE)
            )
    );

    private ModItems() {
    }
}

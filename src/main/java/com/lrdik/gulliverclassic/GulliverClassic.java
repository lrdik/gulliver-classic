package com.lrdik.gulliverclassic;

import com.lrdik.gulliverclassic.client.GulliverClientSetup;
import com.lrdik.gulliverclassic.effect.ModEffects;
import com.lrdik.gulliverclassic.event.GulliverEvents;
import com.lrdik.gulliverclassic.item.ModCreativeTabs;
import com.lrdik.gulliverclassic.item.ModItems;
import com.lrdik.gulliverclassic.potion.ModPotions;
import com.lrdik.gulliverclassic.size.ModAttachments;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(GulliverClassic.MODID)
public class GulliverClassic {
    public static final String MODID = "gulliverclassic";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GulliverClassic(IEventBus modEventBus, ModContainer modContainer) {
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModEffects.MOB_EFFECTS.register(modEventBus);
        ModPotions.POTIONS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        com.lrdik.gulliverclassic.sound.ModSounds.SOUND_EVENTS.register(modEventBus);

        NeoForge.EVENT_BUS.register(new GulliverEvents());
        NeoForge.EVENT_BUS.addListener(ModPotions::registerBrewingRecipes);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            GulliverClientSetup.registerConfigScreen(modContainer);
        }
        LOGGER.info("Gulliver Classic initialized!");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}

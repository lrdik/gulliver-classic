package com.lrdik.gulliverclassic.client;

import com.lrdik.gulliverclassic.GulliverClassic;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = GulliverClassic.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GulliverClientEvents {
    private GulliverClientEvents() {
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new GulliverPlayerLayer(playerRenderer));
            }
        }
    }
}

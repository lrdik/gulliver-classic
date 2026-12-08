package com.lrdik.gulliverclassic.advancement;

import com.lrdik.gulliverclassic.GulliverClassic;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

public final class GulliverAdvancements {
    private GulliverAdvancements() {
    }

    public static void grant(ServerPlayer player, String advancementPath, String criterion) {
        if (player.getServer() == null) {
            return;
        }
        AdvancementHolder holder = player.getServer().getAdvancements().get(GulliverClassic.id(advancementPath));
        if (holder != null) {
            player.getAdvancements().award(holder, criterion);
        }
    }
}

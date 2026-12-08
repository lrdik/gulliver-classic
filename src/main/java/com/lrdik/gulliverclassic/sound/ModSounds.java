package com.lrdik.gulliverclassic.sound;

import com.lrdik.gulliverclassic.GulliverClassic;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, GulliverClassic.MODID);

    /** Original procedurally-synthesized airy wind whoosh for paper gliding. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PAPER_GLIDE = SOUND_EVENTS.register(
            "paper_glide",
            () -> SoundEvent.createVariableRangeEvent(GulliverClassic.id("paper_glide"))
    );

    private ModSounds() {
    }
}

package com.lrdik.gulliverclassic.size;

import com.lrdik.gulliverclassic.GulliverClassic;
import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GulliverClassic.MODID);

    /**
     * Persistent base scale set via commands (defaults to 1.0).
     * Active status effects multiply on top of this value.
     */
    public static final Supplier<AttachmentType<Double>> BASE_SCALE = ATTACHMENT_TYPES.register(
            "base_scale",
            () -> AttachmentType.builder(() -> 1.0D)
                    .serialize(Codec.DOUBLE)
                    .build()
    );

    /**
     * Normalized flight stamina (0.0 to 1.0) for flying mounts ridden by tiny players.
     */
    public static final Supplier<AttachmentType<Double>> FLIGHT_STAMINA = ATTACHMENT_TYPES.register(
            "flight_stamina",
            () -> AttachmentType.builder(() -> 1.0D)
                    .serialize(Codec.DOUBLE)
                    .build()
    );

    /**
     * True when a flying mount has fully depleted its stamina and must rest on the ground to >= 30%.
     */
    public static final Supplier<AttachmentType<Boolean>> FLIGHT_EXHAUSTED = ATTACHMENT_TYPES.register(
            "flight_exhausted",
            () -> AttachmentType.builder(() -> Boolean.FALSE)
                    .serialize(Codec.BOOL)
                    .build()
    );

    private ModAttachments() {
    }
}

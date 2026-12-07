package com.lrdik.gulliverclassic.sound;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.List;

/**
 * Handles size-based pitch/volume scaling for entity sounds, heavy giant footsteps + dust rings,
 * giant landing impacts, and subtle gadget audio cues.
 */
public final class GulliverSounds {
    private static final double EPSILON = 0.04D;

    // Guard to avoid double-pitching our own custom giant thud / tiny squish sounds
    private static boolean playingCustomSound = false;

    private GulliverSounds() {
    }

    public static float computePitchMultiplier(double scale) {
        if (Math.abs(scale - 1.0D) < EPSILON) {
            return 1.0F;
        }
        double exp = scale < 1.0D ? -0.35D : -0.32D;
        return Mth.clamp((float) Math.pow(scale, exp), 0.45F, 2.0F);
    }

    public static float computeVolumeMultiplier(double scale) {
        if (Math.abs(scale - 1.0D) < EPSILON) {
            return 1.0F;
        }
        if (scale < 1.0D) {
            return Math.max(0.42F, (float) Math.pow(scale, 0.30D));
        }
        return Math.min(2.1F, (float) Math.pow(scale, 0.34D));
    }

    public static void handleSoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
        if (playingCustomSound || !Config.ENABLE_SIZE_SOUNDS.get()) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        applySizeAudio(event, living);
    }

    public static void handleSoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        if (playingCustomSound || !Config.ENABLE_SIZE_SOUNDS.get()) {
            return;
        }

        SoundSource source = event.getSource();
        if (source != SoundSource.PLAYERS && source != SoundSource.HOSTILE && source != SoundSource.NEUTRAL) {
            return;
        }

        Level level = event.getLevel();
        Vec3 pos = event.getPosition();
        AABB searchBox = new AABB(pos, pos).inflate(0.95D);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, searchBox);

        LivingEntity best = null;
        double bestDistSqr = Double.MAX_VALUE;
        for (LivingEntity candidate : nearby) {
            if (!matchesSoundSource(candidate, source)) {
                continue;
            }
            double scale = SizeManager.getCurrentScale(candidate);
            if (Math.abs(scale - 1.0D) < EPSILON) {
                continue;
            }
            double distSqr = candidate.position().distanceToSqr(pos);
            if (distSqr < bestDistSqr) {
                bestDistSqr = distSqr;
                best = candidate;
            }
        }

        if (best != null) {
            applySizeAudio(event, best);
        }
    }

    private static void applySizeAudio(PlayLevelSoundEvent event, LivingEntity entity) {
        double scale = SizeManager.getCurrentScale(entity);
        if (Math.abs(scale - 1.0D) < EPSILON) {
            return;
        }

        float newPitch = Mth.clamp(event.getOriginalPitch() * computePitchMultiplier(scale), 0.45F, 2.0F);
        float newVolume = Mth.clamp(event.getOriginalVolume() * computeVolumeMultiplier(scale), 0.05F, 3.0F);
        event.setNewPitch(newPitch);
        event.setNewVolume(newVolume);
    }

    private static boolean matchesSoundSource(LivingEntity entity, SoundSource source) {
        if (source == SoundSource.PLAYERS) {
            return entity instanceof Player;
        }
        if (source == SoundSource.HOSTILE) {
            return entity instanceof Enemy;
        }
        if (source == SoundSource.NEUTRAL) {
            return !(entity instanceof Player) && !(entity instanceof Enemy);
        }
        return false;
    }

    /**
     * Triggers a deep booming footstep thud + ground dust particles whenever a giant completes a stride.
     */
    public static void tickGiantFootstep(LivingEntity giant) {
        if (!Config.ENABLE_GIANT_FOOTSTEPS.get() || !(giant.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!giant.onGround() || giant.isShiftKeyDown()) {
            return;
        }

        double scale = SizeManager.getCurrentScale(giant);
        double strideDist = 1.15D * Math.sqrt(scale);
        int prevStep = (int) Math.floor(giant.walkDistO / strideDist);
        int currStep = (int) Math.floor(giant.walkDist / strideDist);
        if (currStep <= prevStep) {
            return;
        }

        float volume = Mth.clamp((float) (0.35D + scale * 0.14D), 0.45F, 1.5F);
        float pitch = Mth.clamp((float) (0.64D - scale * 0.025D), 0.44F, 0.62F);

        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                SoundEvents.RAVAGER_STEP, giant instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL,
                volume, pitch);

        spawnGroundDustRing(serverLevel, giant, scale, 8 + (int) (scale * 2), 0.35D * scale);
    }

    /**
     * Triggers a heavy booming impact thud + dust shockwave when a giant lands from a jump or fall.
     */
    public static void playGiantLanding(LivingEntity giant, float fallDistance) {
        if (!Config.ENABLE_GIANT_FOOTSTEPS.get() || !(giant.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double scale = SizeManager.getCurrentScale(giant);
        float intensity = Mth.clamp(fallDistance / 4.0F, 0.5F, 2.0F);
        float volume = Mth.clamp((float) ((0.65D + scale * 0.16D) * intensity), 0.7F, 2.2F);
        float pitch = Mth.clamp((float) (0.56D - scale * 0.018D), 0.42F, 0.55F);
        SoundSource source = giant instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL;

        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                SoundEvents.RAVAGER_STEP, source, volume, pitch);
        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                SoundEvents.GENERIC_BIG_FALL, source, volume * 0.85F, pitch);

        int dustCount = (int) Mth.clamp((14 + scale * 4) * intensity, 14, 64);
        spawnGroundDustRing(serverLevel, giant, scale, dustCount, 0.55D * scale);
        serverLevel.sendParticles(
                ParticleTypes.CAMPFIRE_COSY_SMOKE,
                giant.getX(),
                giant.getY() + 0.15D,
                giant.getZ(),
                (int) Math.min(12, 3 + scale),
                0.35D * scale,
                0.08D,
                0.35D * scale,
                0.02D
        );
    }

    public static void playTinySlimeSquish(Player player) {
        if (!Config.ENABLE_SIZE_SOUNDS.get() || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        playCustom(serverLevel, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.16F, 1.65F + player.getRandom().nextFloat() * 0.25F);
    }

    public static void playPaperUpdraftRustle(Player player) {
        if (!Config.ENABLE_SIZE_SOUNDS.get() || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        playCustom(serverLevel, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.35F, 1.35F + player.getRandom().nextFloat() * 0.2F);
    }

    private static void spawnGroundDustRing(ServerLevel level, LivingEntity giant, double scale, int count, double radius) {
        BlockPos below = BlockPos.containing(giant.getX(), giant.getY() - 0.2D, giant.getZ());
        BlockState state = level.getBlockState(below);
        if (state.isAir()) {
            return;
        }
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, state);
        level.sendParticles(
                particle,
                giant.getX(),
                giant.getY() + 0.08D,
                giant.getZ(),
                count,
                radius,
                0.08D,
                radius,
                0.08D + scale * 0.015D
        );
    }

    private static void playCustom(
            ServerLevel level,
            double x,
            double y,
            double z,
            SoundEvent sound,
            SoundSource source,
            float volume,
            float pitch
    ) {
        playingCustomSound = true;
        try {
            level.playSound(null, x, y, z, sound, source, volume, pitch);
        } finally {
            playingCustomSound = false;
        }
    }
}

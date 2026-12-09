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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.List;

/**
 * Handles size-based pitch/volume scaling for entity sounds, heavy bassy default giant footsteps + dust rings,
 * giant landing impacts, and client-reliable gadget audio cues.
 */
public final class GulliverSounds {
    private static final double EPSILON = 0.04D;

    // Guard to avoid double-pitching our own custom giant thud / tiny gadget sounds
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
     * Triggers a deep, coarse bass version of the block's default step/fall sound + ground dust ring
     * whenever a giant completes a stride.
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

        BlockPos below = BlockPos.containing(giant.getX(), giant.getY() - 0.2D, giant.getZ());
        BlockState state = serverLevel.getBlockState(below);
        if (state.isAir()) {
            return;
        }

        SoundType soundType = state.getSoundType(serverLevel, below, giant);
        SoundSource source = giant instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL;
        float volume = Mth.clamp((float) (0.75D + scale * 0.16D), 0.85F, 1.9F);
        float pitch = Mth.clamp((float) (0.56D - scale * 0.020D), 0.40F, 0.54F);

        // Layer the block's natural step sound + its deeper fall thud for a heavy, gritty bass step
        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                soundType.getStepSound(), source, volume, pitch);
        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                soundType.getFallSound(), source, volume * 0.65F, Math.max(0.38F, pitch - 0.06F));

        spawnGroundDustRing(serverLevel, giant, state, scale, 8 + (int) (scale * 2), 0.35D * scale);
    }

    /**
     * Triggers a heavy bass impact using the ground block's natural fall/break sounds + dust shockwave.
     */
    public static void playGiantLanding(LivingEntity giant, float fallDistance) {
        if (!Config.ENABLE_GIANT_FOOTSTEPS.get() || !(giant.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos below = BlockPos.containing(giant.getX(), giant.getY() - 0.2D, giant.getZ());
        BlockState state = serverLevel.getBlockState(below);
        double scale = SizeManager.getCurrentScale(giant);
        float intensity = Mth.clamp(fallDistance / 4.0F, 0.55F, 2.0F);
        float volume = Mth.clamp((float) ((0.85D + scale * 0.18D) * intensity), 0.9F, 2.2F);
        float pitch = Mth.clamp((float) (0.50D - scale * 0.016D), 0.38F, 0.48F);
        SoundSource source = giant instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL;

        if (!state.isAir()) {
            SoundType soundType = state.getSoundType(serverLevel, below, giant);
            playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                    soundType.getFallSound(), source, volume, pitch);
            playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                    soundType.getBreakSound(), source, volume * 0.45F, Math.max(0.38F, pitch - 0.05F));
            int dustCount = (int) Mth.clamp((14 + scale * 4) * intensity, 14, 64);
            spawnGroundDustRing(serverLevel, giant, state, scale, dustCount, 0.55D * scale);
        }

        playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                SoundEvents.GENERIC_BIG_FALL, source, volume * 0.70F, pitch);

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

    public static void playGiantGroundSlam(LivingEntity giant, double radius) {
        if (!(giant.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double scale = SizeManager.getCurrentScale(giant);
        BlockPos below = BlockPos.containing(giant.getX(), giant.getY() - 0.2D, giant.getZ());
        BlockState state = serverLevel.getBlockState(below);
        SoundSource source = giant instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL;

        if (Config.ENABLE_GIANT_FOOTSTEPS.get()) {
            float volume = Mth.clamp((float) (1.1D + scale * 0.18D), 1.2F, 2.5F);
            float pitch = Mth.clamp((float) (0.58D - scale * 0.02D), 0.42F, 0.56F);
            playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                    SoundEvents.MACE_SMASH_GROUND, source, volume, pitch);
            if (!state.isAir()) {
                SoundType soundType = state.getSoundType(serverLevel, below, giant);
                playCustom(serverLevel, giant.getX(), giant.getY(), giant.getZ(),
                        soundType.getBreakSound(), source, volume * 0.75F, Math.max(0.38F, pitch - 0.05F));
            }
        }

        // Thick, organic billowing smoke & scattered ground debris across the shockwave zone (not a rigid ring)
        var rand = serverLevel.random;
        BlockParticleOption blockDust = !state.isAir() ? new BlockParticleOption(ParticleTypes.BLOCK, state) : null;

        int smokePuffs = 42 + (int) (scale * 10);
        for (int i = 0; i < smokePuffs; i++) {
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = radius * (0.12D + Math.pow(rand.nextDouble(), 0.70D) * 0.95D);
            double px = giant.getX() + Math.cos(angle) * dist;
            double py = giant.getY() + 0.06D + rand.nextDouble() * 0.48D;
            double pz = giant.getZ() + Math.sin(angle) * dist;

            double spreadXZ = 0.18D + rand.nextDouble() * 0.32D;
            double spreadY = 0.08D + rand.nextDouble() * 0.22D;

            if (rand.nextFloat() < 0.68F) {
                serverLevel.sendParticles(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px, py, pz,
                        1 + (rand.nextFloat() < 0.35F ? 1 : 0),
                        spreadXZ, spreadY, spreadXZ,
                        0.015D + rand.nextDouble() * 0.035D
                );
            } else {
                serverLevel.sendParticles(
                        ParticleTypes.POOF,
                        px, py, pz,
                        1 + rand.nextInt(2),
                        spreadXZ * 0.9D, spreadY, spreadXZ * 0.9D,
                        0.04D + rand.nextDouble() * 0.07D
                );
            }
        }

        if (blockDust != null) {
            int debrisClumps = 28 + (int) (scale * 6);
            for (int i = 0; i < debrisClumps; i++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                double dist = radius * (0.15D + rand.nextDouble() * 0.85D);
                double px = giant.getX() + Math.cos(angle) * dist;
                double py = giant.getY() + 0.10D + rand.nextDouble() * 0.30D;
                double pz = giant.getZ() + Math.sin(angle) * dist;
                serverLevel.sendParticles(
                        blockDust,
                        px, py, pz,
                        2 + rand.nextInt(3),
                        0.28D, 0.22D, 0.28D,
                        0.12D + rand.nextDouble() * 0.14D
                );
            }
        }
    }

    public static void playTinySlimeSquish(Player player) {
        if (!Config.ENABLE_SIZE_SOUNDS.get() || !player.level().isClientSide()) {
            return;
        }
        playLocalCustom(player, SoundEvents.SLIME_SQUISH_SMALL, 0.48F, 1.50F + player.getRandom().nextFloat() * 0.25F);
    }

    public static void playPaperGlideRustle(Player player, boolean updraft) {
        if (!Config.ENABLE_SIZE_SOUNDS.get() || !player.level().isClientSide()) {
            return;
        }
        float jitter = player.getRandom().nextFloat();
        // Original synthesized wind-in-flight whoosh (3 variants); updrafts rush louder & higher
        if (updraft) {
            playLocalCustom(player, ModSounds.PAPER_GLIDE.get(), 0.55F, 1.15F + jitter * 0.12F);
        } else {
            playLocalCustom(player, ModSounds.PAPER_GLIDE.get(), 0.38F, 0.95F + jitter * 0.12F);
        }
    }

    public static void playLilyPadPaddle(Player player, boolean submerging) {
        if (!Config.ENABLE_SIZE_SOUNDS.get() || !player.level().isClientSide()) {
            return;
        }
        if (submerging) {
            playLocalCustom(player, SoundEvents.GENERIC_SPLASH, 0.30F, 1.45F + player.getRandom().nextFloat() * 0.15F);
        } else {
            playLocalCustom(player, SoundEvents.GENERIC_SWIM, 0.32F, 1.50F + player.getRandom().nextFloat() * 0.20F);
        }
    }

    private static void spawnGroundDustRing(ServerLevel level, LivingEntity giant, BlockState state, double scale, int count, double radius) {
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

    private static void playLocalCustom(Player player, SoundEvent sound, float volume, float pitch) {
        playingCustomSound = true;
        try {
            player.level().playLocalSound(
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    sound,
                    SoundSource.PLAYERS,
                    volume,
                    pitch,
                    false
            );
        } finally {
            playingCustomSound = false;
        }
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

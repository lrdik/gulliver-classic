package com.lrdik.gulliverclassic.ai;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Classic Gulliver survival AI: small animals (stray cats, ocelots, foxes, chickens)
 * view tiny players as bite-sized prey and chase them unless they hide in tall grass.
 */
public class HuntTinyPlayerGoal extends Goal {
    private final PathfinderMob predator;
    private final double speedModifier;
    private final float attackDamage;
    private final double baseRange;
    private final boolean pounces;

    private Player targetPlayer;
    private int attackCooldown;
    private int recalcPathTimer;

    public HuntTinyPlayerGoal(
            PathfinderMob predator,
            double speedModifier,
            float attackDamage,
            double baseRange,
            boolean pounces
    ) {
        this.predator = predator;
        this.speedModifier = speedModifier;
        this.attackDamage = attackDamage;
        this.baseRange = baseRange;
        this.pounces = pounces;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!Config.ENABLE_TINY_PREDATORS.get()
                || this.predator.isBaby()
                || this.predator.isPassenger()
                || this.predator.isVehicle()) {
            return false;
        }
        if (this.predator instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        // Only scan every few ticks to keep server tick cost tiny
        if (this.predator.getRandom().nextInt(8) != 0) {
            return false;
        }

        List<Player> candidates = this.predator.level().getEntitiesOfClass(
                Player.class,
                this.predator.getBoundingBox().inflate(this.baseRange, 4.0D, this.baseRange),
                this::isValidPrey
        );

        Player closest = null;
        double closestDistSqr = Double.MAX_VALUE;
        for (Player candidate : candidates) {
            double visibility = candidate.getVisibilityPercent(this.predator);
            double maxDist = Math.max(1.0D, this.baseRange * visibility);
            double distSqr = this.predator.distanceToSqr(candidate);
            if (distSqr <= maxDist * maxDist && this.predator.getSensing().hasLineOfSight(candidate)) {
                if (distSqr < closestDistSqr) {
                    closestDistSqr = distSqr;
                    closest = candidate;
                }
            }
        }

        if (closest == null) {
            return false;
        }

        this.targetPlayer = closest;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!Config.ENABLE_TINY_PREDATORS.get()
                || this.predator.isVehicle()
                || this.targetPlayer == null
                || !isValidPrey(this.targetPlayer)) {
            return false;
        }
        if (this.predator instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }

        double visibility = this.targetPlayer.getVisibilityPercent(this.predator);
        double keepDist = Math.max(1.6D, this.baseRange * visibility * 1.35D);
        return this.predator.distanceToSqr(this.targetPlayer) <= keepDist * keepDist;
    }

    @Override
    public void start() {
        this.recalcPathTimer = 0;
        this.attackCooldown = 0;
    }

    @Override
    public void stop() {
        this.targetPlayer = null;
        this.predator.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.targetPlayer == null) {
            return;
        }

        this.predator.getLookControl().setLookAt(this.targetPlayer, 30.0F, 30.0F);
        double distSqr = this.predator.distanceToSqr(this.targetPlayer);

        if (--this.recalcPathTimer <= 0) {
            this.recalcPathTimer = 6 + this.predator.getRandom().nextInt(5);
            this.predator.getNavigation().moveTo(this.targetPlayer, this.speedModifier);
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }

        // Small pounce when cats/foxes close in on tiny prey
        if (this.pounces && this.predator.onGround() && distSqr > 1.2D && distSqr < 5.5D && this.predator.getRandom().nextInt(18) == 0) {
            Vec3 toPrey = this.targetPlayer.position().subtract(this.predator.position()).normalize();
            this.predator.setDeltaMovement(
                    toPrey.x * 0.42D,
                    0.28D,
                    toPrey.z * 0.42D
            );
        }

        double reach = (this.predator.getBbWidth() * 0.65D) + (this.targetPlayer.getBbWidth() * 0.65D) + 0.35D;
        if (distSqr <= reach * reach && this.attackCooldown <= 0) {
            this.attackCooldown = 20;
            this.predator.swing(InteractionHand.MAIN_HAND);
            this.targetPlayer.hurt(this.predator.damageSources().mobAttack(this.predator), this.attackDamage);
        }
    }

    private boolean isValidPrey(Player player) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!SizeManager.isTiny(player)) {
            return false;
        }
        // Only hunt if predator is meaningfully bigger than the shrunk player
        return SizeManager.getCurrentScale(this.predator) >= SizeManager.getCurrentScale(player) * 1.5D;
    }
}

package com.toto.entity;

import com.toto.ai.TotoTuning;
import com.toto.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * El troll se infla como un creeper y explota. La explosion es propia:
 * no rompe bloques, no destruye items tirados y no atraviesa paredes (hace falta vista directa).
 */
public class TrollExplodeGoal extends Goal {
    private final TotoEntity toto;
    private Player target;
    private int swell;
    private int nextAllowedTick = 0;

    public TrollExplodeGoal(TotoEntity toto) {
        this.toto = toto;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static boolean holdingMotish(Player p) {
        return p.getMainHandItem().is(ModItems.MOTISH) || p.getOffhandItem().is(ModItems.MOTISH);
    }

    @Override
    public boolean canUse() {
        if (!toto.isTroll() || toto.tickCount < nextAllowedTick) {
            return false;
        }
        Player p = toto.level().getNearestPlayer(toto, TotoTuning.TROLL_EXPLOSION_TRIGGER_DIST);
        if (p == null || !p.isAlive() || p.isSpectator() || !toto.hasLineOfSight(p) || holdingMotish(p)) {
            return false;
        }
        if (toto.getRandom().nextInt(10) != 0) {
            return false; // no explota en cuanto te acercas
        }
        this.target = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        double r = TotoTuning.TROLL_EXPLOSION_TRIGGER_DIST + 3.0D;
        return toto.isTroll() && swell < TotoTuning.TROLL_EXPLOSION_FUSE_TICKS
                && target != null && target.isAlive() && !holdingMotish(target)
                && toto.distanceToSqr(target) <= r * r;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.swell = 0;
        toto.getNavigation().stop();
        toto.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
    }

    @Override
    public void stop() {
        this.swell = 0;
        toto.setSwell(0);
        this.target = null;
    }

    @Override
    public void tick() {
        toto.getNavigation().stop();
        toto.getLookControl().setLookAt(target, 30.0F, 30.0F);

        swell++;
        toto.setSwell(swell);

        if (swell >= TotoTuning.TROLL_EXPLOSION_FUSE_TICKS) {
            explode();
            nextAllowedTick = toto.tickCount + TotoTuning.TROLL_EXPLOSION_COOLDOWN_TICKS
                    + toto.getRandom().nextInt(200);
        }
    }

    private void explode() {
        Level level = toto.level();
        double radius = TotoTuning.TROLL_EXPLOSION_RADIUS;

        level.playSound(null, toto.getX(), toto.getY(), toto.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5F, 1.0F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    toto.getX(), toto.getY() + 1.0D, toto.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        for (Player p : level.getEntitiesOfClass(Player.class, toto.getBoundingBox().inflate(radius))) {
            double dist = Math.sqrt(toto.distanceToSqr(p));
            if (dist > radius || !toto.hasLineOfSight(p)) {
                continue; // una pared lo protege
            }
            double falloff = 1.0D - dist / radius;
            float damage = (float) (TotoTuning.TROLL_EXPLOSION_MAX_DAMAGE * falloff);
            if (p.hurt(toto.damageSources().explosion(toto, toto), damage)) {
                Vec3 away = p.position().subtract(toto.position());
                Vec3 dir = new Vec3(away.x, 0.0D, away.z).normalize();
                double kb = TotoTuning.TROLL_EXPLOSION_KNOCKBACK * Math.max(0.3D, falloff);
                p.push(dir.x * kb, 0.45D * Math.max(0.3D, falloff), dir.z * kb);
                p.hurtMarked = true;
            }
        }
    }
}

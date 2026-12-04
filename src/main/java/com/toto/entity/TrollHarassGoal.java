package com.toto.entity;

import com.toto.ai.TotoTuning;
import com.toto.registry.ModSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Toto en modo troll: persigue al jugador, le da golpes suaves con empujon y se burla.
 * Se detiene solo cuando deja de ser troll (por ejemplo, al darle motish).
 */
public class TrollHarassGoal extends Goal {
    private final TotoEntity toto;
    private Player target;
    private int hitCooldown;
    private int repathCooldown;

    public TrollHarassGoal(TotoEntity toto) {
        this.toto = toto;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!toto.isTroll()) {
            return false;
        }
        Player p = toto.level().getNearestPlayer(toto, TotoTuning.TROLL_CHASE_RANGE);
        if (p == null || !p.isAlive() || p.isSpectator()) {
            return false;
        }
        this.target = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        double r = TotoTuning.TROLL_CHASE_RANGE + 8.0D;
        return toto.isTroll() && target != null && target.isAlive() && !target.isSpectator()
                && toto.distanceToSqr(target) <= r * r;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.hitCooldown = 20;   // pequeño margen antes del primer golpe
        this.repathCooldown = 0;
    }

    @Override
    public void stop() {
        toto.getNavigation().stop();
        this.target = null;
    }

    @Override
    public void tick() {
        toto.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (--repathCooldown <= 0) {
            repathCooldown = 10;
            toto.getNavigation().moveTo(target, TotoTuning.TROLL_CHASE_SPEED);
        }

        if (hitCooldown > 0) {
            hitCooldown--;
        }

        if (hitCooldown <= 0 && toto.distanceToSqr(target) <= 4.0D) {
            toto.swing(InteractionHand.MAIN_HAND);
            if (target.hurt(toto.damageSources().mobAttack(toto), (float) TotoTuning.TROLL_HIT_DAMAGE)) {
                Vec3 away = target.position().subtract(toto.position());
                Vec3 dir = new Vec3(away.x, 0.0D, away.z).normalize();
                target.push(dir.x * 0.5D, 0.25D, dir.z * 0.5D);
                target.hurtMarked = true;
            }
            // Burla de vez en cuando (ademas de lo que ya dice solo)
            if (toto.getRandom().nextInt(3) == 0) {
                toto.speak(ModSounds.TROLL);
            }
            hitCooldown = TotoTuning.TROLL_HIT_COOLDOWN_TICKS;
        }
    }
}
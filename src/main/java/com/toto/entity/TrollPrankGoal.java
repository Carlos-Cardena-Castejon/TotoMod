package com.toto.entity;

import com.toto.ai.TotoPrank;
import com.toto.ai.TotoTuning;
import com.toto.registry.ModSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Troleos a distancia del troll: bolas de nieve, huevos y flechas con efecto al azar.
 * No usa banderas de movimiento, asi que corre a la vez que TrollHarassGoal (puede perseguir y lanzar).
 * Solo ataca si tiene linea de vista: por una ventana o un hueco pasan, por una pared no.
 */
public class TrollPrankGoal extends Goal {
    private enum ArrowKind { DAMAGE, POISON, LEVITATION }

    private final TotoEntity toto;
    private Player target;
    private int cooldown = 40;

    public TrollPrankGoal(TotoEntity toto) {
        this.toto = toto;
    }

    @Override
    public boolean canUse() {
        if (!toto.isTroll()) {
            return false;
        }
        Player p = toto.level().getNearestPlayer(toto, TotoTuning.TROLL_RANGED_MAX_DIST);
        if (p == null || !p.isAlive() || p.isSpectator() || !toto.hasLineOfSight(p)) {
            return false;
        }
        this.target = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        double r = TotoTuning.TROLL_RANGED_MAX_DIST + 4.0D;
        return toto.isTroll() && target != null && target.isAlive() && !target.isSpectator()
                && toto.distanceToSqr(target) <= r * r && toto.hasLineOfSight(target);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        this.target = null;
    }

    @Override
    public void tick() {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        double min = TotoTuning.TROLL_RANGED_MIN_DIST;
        if (toto.distanceToSqr(target) < min * min) {
            return; // muy cerca: de eso se encarga el golpe cuerpo a cuerpo
        }

        toto.getLookControl().setLookAt(target, 30.0F, 30.0F);
        toto.swing(InteractionHand.MAIN_HAND);

        TotoPrank prank = TotoPrank.fromIndex(toto.getRandom().nextInt(TotoPrank.values().length));
        switch (prank) {
            case SNOWBALL -> {
                shoot(new Snowball(toto.level(), toto), 1.6F, 10.0F);
                toto.playSound(SoundEvents.SNOWBALL_THROW, 1.0F, 1.0F);
            }
            case EGG -> {
                shoot(new ThrownEgg(toto.level(), toto), 1.6F, 10.0F);
                toto.playSound(SoundEvents.EGG_THROW, 1.0F, 1.0F);
            }
            case ARROW -> shootArrow();
        }

        if (toto.getRandom().nextInt(3) == 0) {
            toto.speak(ModSounds.TROLL);
        }
        cooldown = TotoTuning.TROLL_RANGED_COOLDOWN_TICKS + toto.getRandom().nextInt(40);
    }

    private void shootArrow() {
        Arrow arrow = new Arrow(toto.level(), toto);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

        ArrowKind kind = ArrowKind.values()[toto.getRandom().nextInt(ArrowKind.values().length)];
        switch (kind) {
            case DAMAGE -> arrow.setBaseDamage(TotoTuning.TROLL_ARROW_DAMAGE);
            case POISON -> {
                arrow.setBaseDamage(0.5D);
                arrow.addEffect(new MobEffectInstance(MobEffects.POISON, TotoTuning.TROLL_ARROW_POISON_TICKS, 0));
            }
            case LEVITATION -> {
                arrow.setBaseDamage(0.5D);
                arrow.addEffect(new MobEffectInstance(MobEffects.LEVITATION, TotoTuning.TROLL_ARROW_LEVITATION_TICKS, 0));
            }
        }

        // Arco en la mano solo mientras dispara
        toto.holdItemFor(new ItemStack(Items.BOW), 20);
        shoot(arrow, 1.6F, 8.0F);
        toto.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (toto.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    private void shoot(Projectile projectile, float speed, float inaccuracy) {
        double dx = target.getX() - toto.getX();
        double dy = target.getY(0.5D) - projectile.getY();
        double dz = target.getZ() - toto.getZ();
        double h = Math.sqrt(dx * dx + dz * dz) * 0.2D;
        projectile.shoot(dx, dy + h, dz, speed, inaccuracy);
        toto.level().addFreshEntity(projectile);
    }
}

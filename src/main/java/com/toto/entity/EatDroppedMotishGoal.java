package com.toto.entity;

import com.toto.ai.TotoTuning;
import com.toto.registry.ModItems;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Un troll corre a comerse una motish tirada cerca (por ejemplo, lanzada por una ventana).
 * Al comerla se calma, igual que si se la dieras en la mano.
 */
public class EatDroppedMotishGoal extends Goal {
    private final TotoEntity toto;
    private ItemEntity target;
    private int repathCooldown;

    public EatDroppedMotishGoal(TotoEntity toto) {
        this.toto = toto;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!toto.isTroll() || toto.tickCount % 10 != 0) {
            return false; // se revisa solo cada medio segundo para no gastar de mas
        }
        List<ItemEntity> items = toto.level().getEntitiesOfClass(
                ItemEntity.class,
                toto.getBoundingBox().inflate(TotoTuning.MOTISH_SEEK_RANGE),
                item -> item.isAlive() && item.getItem().is(ModItems.MOTISH)
        );
        this.target = items.stream()
                .min(Comparator.comparingDouble(toto::distanceToSqr))
                .orElse(null);
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return toto.isTroll() && target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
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
            toto.getNavigation().moveTo(target, 1.3D);
        }

        if (toto.distanceToSqr(target) < 2.25D) {
            target.getItem().shrink(1);
            if (target.getItem().isEmpty()) {
                target.discard();
            }
            toto.receiveMotish(null);
        }
    }
}

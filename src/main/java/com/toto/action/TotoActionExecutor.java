package com.toto.action;

import com.toto.ai.TotoActionType;
import com.toto.ai.TotoState;
import com.toto.entity.TotoEntity;
import com.toto.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class TotoActionExecutor {
    private TotoActionExecutor() {
    }

    /**
     * Ejecuta la acción decidida y devuelve una recompensa en [-1.0, 1.0]
     * para retroalimentar el entrenamiento del MLP.
     */
    public static double execute(TotoEntity toto, TotoActionType action) {
        TotoState state = toto.getTotoState();

        return switch (action) {
            case FOLLOW -> executeFollow(toto, state);
            case SEEK_FOOD -> executeSeekFood(toto, state);
            case REST_OR_FLEE -> executeRestOrFlee(toto, state);
            case DEFEND -> executeDefend(toto, state);
        };
    }

    private static double executeFollow(TotoEntity toto, TotoState state) {
        // Solo el chill te sigue por esta via. Neutral te sigue con motish (TemptGoal)
        // y el troll te persigue con su propio goal (TrollHarassGoal).
        if (toto.getMode() != TotoEntity.MODE_CHILL) {
            return 0.0D;
        }

        Player target = null;
        if (toto.getTotoMemory().getBondedPlayerId() != null) {
            target = toto.level().getPlayerByUUID(toto.getTotoMemory().getBondedPlayerId());
        }
        if (target == null) {
            target = toto.level().getNearestPlayer(toto, 20.0D);
        }

        if (target == null) {
            return -0.15D;
        }

        double distSq = toto.distanceToSqr(target);
        if (distSq > 9.0D && state.getEnergia() > 10.0D) {
            toto.getNavigation().moveTo(target, 1.1D);
            state.ajustarEnergia(-0.25D);
            return 0.35D;
        } else if (distSq <= 25.0D) {
            toto.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return 0.25D;
        }
        return -0.05D;
    }

    private static double executeSeekFood(TotoEntity toto, TotoState state) {
        List<ItemEntity> foodItems = toto.level().getEntitiesOfClass(
                ItemEntity.class,
                toto.getBoundingBox().inflate(14.0D),
                item -> item.isAlive() && item.getItem().is(ModItems.MOTISH)
        );

        if (!foodItems.isEmpty()) {
            ItemEntity nearestFood = foodItems.stream()
                    .min(Comparator.comparingDouble(toto::distanceToSqr))
                    .orElse(null);

            if (nearestFood != null) {
                toto.getNavigation().moveTo(nearestFood, 1.2D);
                if (toto.distanceToSqr(nearestFood) < 2.25D) {
                    if (!nearestFood.getItem().isEmpty()) {
                        nearestFood.getItem().shrink(1);
                        if (nearestFood.getItem().isEmpty()) {
                            nearestFood.discard();
                        }
                    }
                    toto.receiveMotish(null);
                    state.ajustarEnergia(8.0D);
                    return 0.90D;
                }
                return 0.30D;
            }
        }

        // Si no hay comida tirada, se acerca al jugador cercano por si tiene comida
        // (en neutral no persigue al jugador: solo busca motish tirada)
        Player player = toto.level().getNearestPlayer(toto, 16.0D);
        if (player != null && toto.getMode() != TotoEntity.MODE_NEUTRAL) {
            toto.getNavigation().moveTo(player, 1.0D);
            return 0.10D;
        }

        return -0.25D;
    }

    private static double executeRestOrFlee(TotoEntity toto, TotoState state) {
        toto.getNavigation().stop();

        LivingEntity threat = toto.getLastHurtByMob();
        if (threat == null || !threat.isAlive()) {
            List<Monster> monsters = toto.level().getEntitiesOfClass(
                    Monster.class,
                    toto.getBoundingBox().inflate(10.0D)
            );
            if (!monsters.isEmpty()) {
                threat = monsters.get(0);
            }
        }

        if (threat != null && threat.isAlive() && toto.distanceToSqr(threat) < 120.0D) {
            Vec3 away = toto.position().subtract(threat.position()).normalize().scale(8.0D);
            toto.getNavigation().moveTo(toto.getX() + away.x, toto.getY(), toto.getZ() + away.z, 1.25D);
            state.ajustarEnergia(-0.35D);
            return 0.45D;
        }

        // Descanso regenera energía y calma el enojo
        state.ajustarEnergia(2.5D);
        state.ajustarEnojo(-1.5D);
        return 0.50D;
    }

    private static double executeDefend(TotoEntity toto, TotoState state) {
        LivingEntity target = toto.getLastHurtByMob();
        if (target == null || !target.isAlive()) {
            List<Monster> monsters = toto.level().getEntitiesOfClass(
                    Monster.class,
                    toto.getBoundingBox().inflate(12.0D)
            );
            if (!monsters.isEmpty()) {
                target = monsters.stream()
                        .min(Comparator.comparingDouble(toto::distanceToSqr))
                        .orElse(null);
            }
        }

        if (target == null || !target.isAlive() || state.getEnergia() < 10.0D) {
            return -0.20D;
        }

        toto.setTarget(target);
        toto.getNavigation().moveTo(target, 1.25D);
        state.ajustarEnergia(-0.50D);

        if (toto.distanceToSqr(target) <= 4.0D && toto.attackAnim == 0.0F) {
            toto.doHurtTarget(target);
            state.ajustarEnojo(-3.0D);
            return 0.75D;
        }

        return 0.25D;
    }
}
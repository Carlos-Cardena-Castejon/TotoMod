package com.toto.ai;

import com.toto.entity.TotoEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class TotoPerception {
    private static final double MAX_PLAYER_DISTANCE = 24.0D;
    private static final double THREAT_RADIUS = 10.0D;

    private TotoPerception() {
    }

    /**
     * Genera el vector de 5 entradas normalizadas en [0.0, 1.0]:
     * [0] Proximidad al jugador más cercano (1.0 = muy cerca, 0.0 = lejos o ausente)
     * [1] Hambre normalizada
     * [2] Enojo normalizado
     * [3] Energía normalizada
     * [4] Nivel de amenaza cercana (0.0 = seguro, 1.0 = peligro inmediato)
     */
    public static double[] sense(TotoEntity toto) {
        TotoState state = toto.getTotoState();

        Player nearestPlayer = toto.level().getNearestPlayer(toto, MAX_PLAYER_DISTANCE);
        double playerProximity = 0.0D;
        if (nearestPlayer != null) {
            double dist = Math.min(toto.distanceTo(nearestPlayer), MAX_PLAYER_DISTANCE);
            playerProximity = 1.0D - (dist / MAX_PLAYER_DISTANCE);
        }

        double normHambre = state.getHambre() / TotoState.MAX_VALUE;
        double normEnojo = state.getEnojo() / TotoState.MAX_VALUE;
        double normEnergia = state.getEnergia() / TotoState.MAX_VALUE;

        List<Monster> nearbyMonsters = toto.level().getEntitiesOfClass(
                Monster.class,
                toto.getBoundingBox().inflate(THREAT_RADIUS)
        );
        double threat = nearbyMonsters.isEmpty() ? 0.0D : Math.min(1.0D, nearbyMonsters.size() / 3.0D);
        if (toto.getLastHurtByMob() != null && toto.tickCount - toto.getLastHurtByMobTimestamp() < 100) {
            threat = 1.0D;
        }

        return new double[]{
                TotoState.clamp(playerProximity * 100.0D) / 100.0D,
                normHambre,
                normEnojo,
                normEnergia,
                threat
        };
    }
}
package com.toto.ai;

import com.toto.entity.TotoEntity;

public class TotoDecisionTree {
    public record DecisionResult(
            TotoActionType action,
            double[] perception,
            double[] mlpProbs,
            TotoFuzzyLogic.FuzzyAssessment fuzzy
    ) {
    }

    private TotoDecisionTree() {
    }

    public static DecisionResult decide(TotoEntity toto, TotoMLP mlp) {
        TotoState state = toto.getTotoState();
        double[] perception = TotoPerception.sense(toto);
        double[] mlpProbs = mlp.predict(perception);
        double threatLevel = perception[4];

        TotoFuzzyLogic.FuzzyAssessment fuzzy = TotoFuzzyLogic.evaluate(state, threatLevel, mlpProbs);

        // Rama 1: Peligro inmediato o enojo elevado
        if (fuzzy.urgenciaSeguridad() >= 0.75D) {
            if (fuzzy.enojoAlto() >= 0.55D && state.getEnergia() > 15.0D) {
                return new DecisionResult(TotoActionType.DEFEND, perception, mlpProbs, fuzzy);
            }
            return new DecisionResult(TotoActionType.REST_OR_FLEE, perception, mlpProbs, fuzzy);
        }

        // Rama 2: Urgencia fisiológica por hambre crítica o energía agotada
        if (fuzzy.hambreCritica() >= 0.70D) {
            return new DecisionResult(TotoActionType.SEEK_FOOD, perception, mlpProbs, fuzzy);
        }

        if (fuzzy.energiaBaja() >= 0.70D) {
            return new DecisionResult(TotoActionType.REST_OR_FLEE, perception, mlpProbs, fuzzy);
        }

        // Rama 3: Elegir la acción con mayor peso difuso combinado
        double[] weights = fuzzy.adjustedWeights();
        int bestIndex = 0;
        double bestScore = weights[0];
        for (int i = 1; i < weights.length; i++) {
            if (weights[i] > bestScore) {
                bestScore = weights[i];
                bestIndex = i;
            }
        }

        return new DecisionResult(TotoActionType.fromIndex(bestIndex), perception, mlpProbs, fuzzy);
    }
}
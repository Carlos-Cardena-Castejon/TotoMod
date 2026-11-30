package com.toto.ai;

public class TotoFuzzyLogic {
    public record FuzzyAssessment(
            double hambreCritica,
            double energiaBaja,
            double enojoAlto,
            double urgenciaSeguridad,
            double[] adjustedWeights
    ) {
    }

    private TotoFuzzyLogic() {
    }

    /**
     * Función de pertenencia triangular/trapezoidal acotada en [0.0, 1.0].
     */
    public static double rampUp(double value, double start, double peak) {
        if (value <= start) {
            return 0.0D;
        }
        if (value >= peak) {
            return 1.0D;
        }
        return (value - start) / (peak - start);
    }

    public static double rampDown(double value, double startZero, double endZero) {
        if (value <= startZero) {
            return 1.0D;
        }
        if (value >= endZero) {
            return 0.0D;
        }
        return (endZero - value) / (endZero - startZero);
    }

    /**
     * Combina las salidas del MLP [FOLLOW, SEEK_FOOD, REST_OR_FLEE, DEFEND]
     * con reglas difusas sobre el estado interno y la amenaza percibida.
     */
    public static FuzzyAssessment evaluate(TotoState state, double threatLevel, double[] mlpProbs) {
        double hambreCritica = rampUp(state.getHambre(), 45.0D, 85.0D);
        double energiaBaja = rampDown(state.getEnergia(), 35.0D, 10.0D);
        double enojoAlto = rampUp(state.getEnojo(), 40.0D, 80.0D);
        double amenazaDifusa = rampUp(threatLevel, 0.2D, 0.8D);

        // Regla difusa de seguridad: amenaza alta + enojo alto -> defender; amenaza alta + cansancio -> huir/descansar
        double urgenciaSeguridad = Math.max(amenazaDifusa, Math.min(enojoAlto, 0.85D));

        double[] adjusted = new double[TotoMLP.OUTPUT_SIZE];
        adjusted[TotoActionType.FOLLOW.getIndex()] =
                mlpProbs[TotoActionType.FOLLOW.getIndex()] * (1.0D - 0.5D * hambreCritica) * (1.0D - 0.4D * energiaBaja);

        adjusted[TotoActionType.SEEK_FOOD.getIndex()] =
                mlpProbs[TotoActionType.SEEK_FOOD.getIndex()] + (0.65D * hambreCritica);

        adjusted[TotoActionType.REST_OR_FLEE.getIndex()] =
                mlpProbs[TotoActionType.REST_OR_FLEE.getIndex()] + (0.60D * energiaBaja) + (0.35D * amenazaDifusa * (1.0D - enojoAlto));

        adjusted[TotoActionType.DEFEND.getIndex()] =
                mlpProbs[TotoActionType.DEFEND.getIndex()] + (0.55D * amenazaDifusa * enojoAlto) + (0.25D * enojoAlto);

        double[] normalized = TotoMLP.softmax(adjusted);

        return new FuzzyAssessment(
                hambreCritica,
                energiaBaja,
                enojoAlto,
                urgenciaSeguridad,
                normalized
        );
    }
}
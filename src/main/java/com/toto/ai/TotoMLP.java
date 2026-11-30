package com.toto.ai;

import java.util.Random;

public class TotoMLP {
    public static final int INPUT_SIZE = 5;
    public static final int HIDDEN_SIZE = 8;
    public static final int OUTPUT_SIZE = 4;

    private final double[][] weightsIH; // [HIDDEN_SIZE][INPUT_SIZE]
    private final double[] biasH;       // [HIDDEN_SIZE]
    private final double[][] weightsHO; // [OUTPUT_SIZE][HIDDEN_SIZE]
    private final double[] biasO;       // [OUTPUT_SIZE]

    private double[] lastInputs = new double[INPUT_SIZE];
    private double[] lastHidden = new double[HIDDEN_SIZE];
    private double[] lastProbs = new double[OUTPUT_SIZE];
    private double learningRate = 0.05D;

    public TotoMLP() {
        this(42L);
    }

    public TotoMLP(long seed) {
        this.weightsIH = new double[HIDDEN_SIZE][INPUT_SIZE];
        this.biasH = new double[HIDDEN_SIZE];
        this.weightsHO = new double[OUTPUT_SIZE][HIDDEN_SIZE];
        this.biasO = new double[OUTPUT_SIZE];
        randomizeWeights(new Random(seed));
    }

    private void randomizeWeights(Random random) {
        double scaleIH = Math.sqrt(1.0D / INPUT_SIZE);
        for (int h = 0; h < HIDDEN_SIZE; h++) {
            for (int i = 0; i < INPUT_SIZE; i++) {
                weightsIH[h][i] = (random.nextDouble() * 2.0D - 1.0D) * scaleIH;
            }
            biasH[h] = (random.nextDouble() * 2.0D - 1.0D) * 0.1D;
        }

        double scaleHO = Math.sqrt(1.0D / HIDDEN_SIZE);
        for (int o = 0; o < OUTPUT_SIZE; o++) {
            for (int h = 0; h < HIDDEN_SIZE; h++) {
                weightsHO[o][h] = (random.nextDouble() * 2.0D - 1.0D) * scaleHO;
            }
            biasO[o] = (random.nextDouble() * 2.0D - 1.0D) * 0.1D;
        }
    }

    public double[] predict(double[] inputs) {
        if (inputs == null || inputs.length != INPUT_SIZE) {
            throw new IllegalArgumentException("Se esperaban exactamente " + INPUT_SIZE + " entradas.");
        }

        this.lastInputs = inputs.clone();
        double[] logits = new double[OUTPUT_SIZE];

        // Capa oculta (8 neuronas con activación tanh)
        for (int h = 0; h < HIDDEN_SIZE; h++) {
            double sum = biasH[h];
            for (int i = 0; i < INPUT_SIZE; i++) {
                sum += weightsIH[h][i] * lastInputs[i];
            }
            lastHidden[h] = Math.tanh(sum);
        }

        // Capa de salida (4 neuronas lineales -> softmax)
        for (int o = 0; o < OUTPUT_SIZE; o++) {
            double sum = biasO[o];
            for (int h = 0; h < HIDDEN_SIZE; h++) {
                sum += weightsHO[o][h] * lastHidden[h];
            }
            logits[o] = sum;
        }

        this.lastProbs = softmax(logits);
        return lastProbs.clone();
    }

    /**
     * Entrenamiento ligero en línea:
     * reward positivo (> 0) refuerza la acción elegida; reward negativo (< 0) la penaliza.
     */
    public void train(TotoActionType chosenAction, double reward) {
        if (lastProbs == null || lastProbs.length != OUTPUT_SIZE) {
            return;
        }

        int actionIdx = chosenAction.getIndex();
        double clampedReward = Math.max(-1.0D, Math.min(1.0D, reward));

        // Objetivo suave alrededor de la distribución actual
        double[] target = lastProbs.clone();
        if (clampedReward >= 0.0D) {
            target[actionIdx] = Math.min(1.0D, target[actionIdx] + 0.25D * clampedReward);
        } else {
            double penalty = 0.25D * Math.abs(clampedReward);
            target[actionIdx] = Math.max(0.0D, target[actionIdx] - penalty);
            double boost = penalty / (OUTPUT_SIZE - 1);
            for (int o = 0; o < OUTPUT_SIZE; o++) {
                if (o != actionIdx) {
                    target[o] = Math.min(1.0D, target[o] + boost);
                }
            }
        }
        target = softmax(target);

        // Gradiente en salida con softmax + entropía cruzada: dL/dz_o = prob_o - target_o
        double[] outputError = new double[OUTPUT_SIZE];
        for (int o = 0; o < OUTPUT_SIZE; o++) {
            outputError[o] = lastProbs[o] - target[o];
        }

        // Gradiente en capa oculta: (W_HO^T * outputError) * (1 - tanh^2(h))
        double[] hiddenError = new double[HIDDEN_SIZE];
        for (int h = 0; h < HIDDEN_SIZE; h++) {
            double sum = 0.0D;
            for (int o = 0; o < OUTPUT_SIZE; o++) {
                sum += weightsHO[o][h] * outputError[o];
            }
            double derivativeTanh = 1.0D - (lastHidden[h] * lastHidden[h]);
            hiddenError[h] = sum * derivativeTanh;
        }

        // Actualizar pesos y sesgos de salida
        for (int o = 0; o < OUTPUT_SIZE; o++) {
            for (int h = 0; h < HIDDEN_SIZE; h++) {
                weightsHO[o][h] -= learningRate * outputError[o] * lastHidden[h];
            }
            biasO[o] -= learningRate * outputError[o];
        }

        // Actualizar pesos y sesgos ocultos
        for (int h = 0; h < HIDDEN_SIZE; h++) {
            for (int i = 0; i < INPUT_SIZE; i++) {
                weightsIH[h][i] -= learningRate * hiddenError[h] * lastInputs[i];
            }
            biasH[h] -= learningRate * hiddenError[h];
        }
    }

    public static double[] softmax(double[] values) {
        double max = Double.NEGATIVE_INFINITY;
        for (double v : values) {
            if (v > max) {
                max = v;
            }
        }

        double sum = 0.0D;
        double[] exp = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            exp[i] = Math.exp(values[i] - max);
            sum += exp[i];
        }

        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = sum == 0.0D ? (1.0D / values.length) : (exp[i] / sum);
        }
        return result;
    }

    public double[][] getWeightsIH() {
        return weightsIH;
    }

    public double[] getBiasH() {
        return biasH;
    }

    public double[][] getWeightsHO() {
        return weightsHO;
    }

    public double[] getBiasO() {
        return biasO;
    }

    public void setLearningRate(double learningRate) {
        this.learningRate = Math.max(0.001D, Math.min(0.5D, learningRate));
    }
}
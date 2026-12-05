package com.toto.entity;

import net.minecraft.util.RandomSource;

/**
 * Aprendizaje por refuerzo simple (bandido multibrazo, epsilon-greedy) para los regalos del chill.
 * Cada categoria de regalo es un "brazo". Si el jugador recoge el regalo, la categoria gana valor;
 * si lo ignora, lo pierde. Con el tiempo Toto regala mas de lo que al jugador le gusta.
 *
 *   valor[c] <- valor[c] + ALPHA * (recompensa - valor[c])
 */
public class TotoGiftLearner {
    public enum Category { FOOD, TOOLS, ARMOR, OTHER }

    private static final double ALPHA = 0.25D;    // que tan rapido aprende
    private static final double EPSILON = 0.20D;  // probabilidad de probar algo al azar (explorar)

    private final double[] q = new double[Category.values().length];

    /** Elige la categoria del siguiente regalo: casi siempre la mejor, a veces una al azar. */
    public Category choose(RandomSource random) {
        Category[] all = Category.values();
        if (random.nextDouble() < EPSILON) {
            return all[random.nextInt(all.length)];
        }
        double best = Double.NEGATIVE_INFINITY;
        for (double v : q) {
            best = Math.max(best, v);
        }
        // Si hay empate (por ejemplo al inicio), se elige al azar entre las mejores
        int ties = 0;
        for (double v : q) {
            if (v == best) ties++;
        }
        int pick = random.nextInt(ties);
        for (int i = 0; i < q.length; i++) {
            if (q[i] == best && pick-- == 0) {
                return all[i];
            }
        }
        return all[0];
    }

    /** Actualiza el valor de la categoria segun la recompensa recibida. */
    public void learn(Category category, double reward) {
        int i = category.ordinal();
        q[i] += ALPHA * (reward - q[i]);
    }

    // Para guardar y cargar en el mundo (NBT)
    public int size() {
        return q.length;
    }

    public double getValue(int index) {
        return q[index];
    }

    public void setValue(int index, double value) {
        q[index] = value;
    }
}

package com.toto.ai;

public class TotoState {
    public static final double MIN_VALUE = 0.0;
    public static final double MAX_VALUE = 100.0;

    private double hambre;
    private double enojo;
    private double energia;
    private double confianza;

    public TotoState() {
        this(20.0, 0.0, 100.0, 50.0);
    }

    public TotoState(double hambre, double enojo, double energia, double confianza) {
        this.hambre = clamp(hambre);
        this.enojo = clamp(enojo);
        this.energia = clamp(energia);
        this.confianza = clamp(confianza);
    }

    public static double clamp(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return MIN_VALUE;
        }
        return Math.max(MIN_VALUE, Math.min(MAX_VALUE, value));
    }

    public double getHambre() {
        return hambre;
    }

    public void setHambre(double hambre) {
        this.hambre = clamp(hambre);
    }

    public void ajustarHambre(double delta) {
        this.hambre = clamp(this.hambre + delta);
    }

    public double getEnojo() {
        return enojo;
    }

    public void setEnojo(double enojo) {
        this.enojo = clamp(enojo);
    }

    public void ajustarEnojo(double delta) {
        this.enojo = clamp(this.enojo + delta);
    }

    public double getEnergia() {
        return energia;
    }

    public void setEnergia(double energia) {
        this.energia = clamp(energia);
    }

    public void ajustarEnergia(double delta) {
        this.energia = clamp(this.energia + delta);
    }

    public double getConfianza() {
        return confianza;
    }

    public void setConfianza(double confianza) {
        this.confianza = clamp(confianza);
    }

    public void ajustarConfianza(double delta) {
        this.confianza = clamp(this.confianza + delta);
    }
}

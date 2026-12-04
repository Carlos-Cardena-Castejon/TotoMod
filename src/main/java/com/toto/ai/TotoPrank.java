package com.toto.ai;

/** Travesuras a distancia del troll. Mas adelante el aprendizaje elegira cual usar. */
public enum TotoPrank {
    SNOWBALL,
    EGG,
    ARROW;

    public static TotoPrank fromIndex(int index) {
        TotoPrank[] all = values();
        return all[Math.floorMod(index, all.length)];
    }
}

package com.toto.ai;

public enum TotoActionType {
    FOLLOW(0),
    SEEK_FOOD(1),
    REST_OR_FLEE(2),
    DEFEND(3);

    private final int index;

    TotoActionType(int index) {
        this.index = index;
    }

    public int getIndex() {
        return index;
    }

    public static TotoActionType fromIndex(int index) {
        for (TotoActionType type : values()) {
            if (type.index == index) {
                return type;
            }
        }
        return FOLLOW;
    }
}

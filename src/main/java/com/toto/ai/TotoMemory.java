package com.toto.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public class TotoMemory {
    public enum InteractionType {
        FED,         // El jugador alimentó a Toto
        HURT,        // El jugador golpeó a Toto
        ACCOMPANIED  // El jugador permaneció cerca de forma pacífica
    }

    public record MemoryEvent(UUID playerId, InteractionType type, long gameTime) {
    }

    private static final int MAX_EVENTS = 32;
    private final Deque<MemoryEvent> events = new ArrayDeque<>();
    private UUID bondedPlayerId;

    public void recordInteraction(UUID playerId, InteractionType type, long gameTime, TotoState state) {
        if (events.size() >= MAX_EVENTS) {
            events.removeFirst();
        }
        events.addLast(new MemoryEvent(playerId, type, gameTime));

        switch (type) {
            case FED -> {
                state.ajustarHambre(-25.0D);
                state.ajustarConfianza(8.0D);
                state.ajustarEnojo(-10.0D);
                if (state.getConfianza() >= 65.0D) {
                    this.bondedPlayerId = playerId;
                }
            }
            case HURT -> {
                state.ajustarEnojo(25.0D);
                state.ajustarConfianza(-15.0D);
                if (playerId != null && playerId.equals(bondedPlayerId) && state.getConfianza() < 30.0D) {
                    this.bondedPlayerId = null;
                }
            }
            case ACCOMPANIED -> {
                state.ajustarConfianza(0.5D);
                state.ajustarEnojo(-1.0D);
            }
        }
    }

    public UUID getBondedPlayerId() {
        return bondedPlayerId;
    }

    public void setBondedPlayerId(UUID bondedPlayerId) {
        this.bondedPlayerId = bondedPlayerId;
    }

    public int countRecentEvents(InteractionType type) {
        int count = 0;
        for (MemoryEvent event : events) {
            if (event.type() == type) {
                count++;
            }
        }
        return count;
    }
}
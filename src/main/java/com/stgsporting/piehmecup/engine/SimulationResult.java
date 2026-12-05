package com.stgsporting.piehmecup.engine;

import java.util.List;

/** Final score plus every event, in chronological order. The score always equals the goals in the events. */
public record SimulationResult(int player1Score, int player2Score, List<SimulatedEvent> events) {

    public SimulationResult {
        events = List.copyOf(events);
    }
}

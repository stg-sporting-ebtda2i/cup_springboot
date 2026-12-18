package com.stgsporting.piehmecup.engine;

import java.util.List;

/**
 * Final score plus every event, in chronological order. The score always equals the goals in the
 * events. {@code maxGameMinute} is the match length in game minutes (the FULL_TIME minute); the
 * client maps a minute to real time as minute * durationSeconds / maxGameMinute.
 */
public record SimulationResult(int player1Score, int player2Score, int maxGameMinute,
                               List<SimulatedEvent> events) {

    public SimulationResult {
        events = List.copyOf(events);
    }
}

package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One event produced by the engine, already in chronological order.
 *
 * @param sequence 1-based position of the event in the match (1, 2, 3, ...), unique and gap-free;
 *                 store it as MatchEvent.sequence
 * @param minute   game minute, 0..maxGameMinute (0 is the kick-off)
 * @param type     event type
 * @param side     which player's team the event is for; null for lifecycle events (they belong to neither team)
 * @param playerId the player involved, or null when there is none
 * @param data     extra details (possibly empty, never null)
 */
public record SimulatedEvent(int sequence, int minute, MatchEventType type, Side side, Long playerId,
                             Map<String, Object> data) {

    public SimulatedEvent {
        data = data == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }
}

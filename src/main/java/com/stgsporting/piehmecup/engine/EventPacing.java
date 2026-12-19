package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;

import java.util.EnumMap;
import java.util.Map;

import static com.stgsporting.piehmecup.enums.MatchEventType.*;

/**
 * How much real time the client needs AFTER each event: the overlay and its sound must finish
 * and the user must notice the next thing. Edit the tables below when a client animation changes.
 */
public final class EventPacing {

    /** Events in the DROP table below with this priority are never removed to make room. */
    public static final int KEEP = 100;

    /** Gap after an event that has no overlay (it is just a card that slides in). */
    private static final double PLAIN_GAP_SECONDS = 1.5;

    private static final Map<MatchEventType, Double> GAP_SECONDS = new EnumMap<>(MatchEventType.class);
    private static final Map<MatchEventType, Integer> DROP_PRIORITY = new EnumMap<>(MatchEventType.class);

    static {
        // Overlay events need a longer gap after them.
        for (MatchEventType t : new MatchEventType[]{GOAL, PENALTY_SCORED, OWN_GOAL, KICK_OFF})
            GAP_SECONDS.put(t, 3.5);
        for (MatchEventType t : new MatchEventType[]{YELLOW_CARD, SECOND_YELLOW_CARD, RED_CARD})
            GAP_SECONDS.put(t, 2.5);
        for (MatchEventType t : new MatchEventType[]{VAR_REVIEW, VAR_GOAL_AWARDED, VAR_GOAL_DISALLOWED,
                VAR_PENALTY_AWARDED, VAR_PENALTY_CANCELLED, VAR_CARD_UPGRADED})
            GAP_SECONDS.put(t, 3.0);
        GAP_SECONDS.put(HALF_TIME, 5.0);
        GAP_SECONDS.put(FULL_TIME, 6.0);

        // When a half is too short for every event, the lowest numbers are dropped first.
        // Everything not listed (goals, scored penalties, red cards, injuries, VAR, disallowed goals) is KEEP.
        DROP_PRIORITY.put(THROW_IN, 1);
        DROP_PRIORITY.put(GOAL_KICK, 1);
        DROP_PRIORITY.put(OFFSIDE, 2);
        DROP_PRIORITY.put(FOUL, 3);
        DROP_PRIORITY.put(FREE_KICK, 3);
        DROP_PRIORITY.put(CORNER_KICK, 3);
        DROP_PRIORITY.put(SHOT_OFF_TARGET, 4);
        DROP_PRIORITY.put(SHOT_BLOCKED, 4);
        DROP_PRIORITY.put(SAVE, 5);
        DROP_PRIORITY.put(WOODWORK_HIT, 5);
        DROP_PRIORITY.put(YELLOW_CARD, 6);          // pinned by the simulation when a second yellow follows
        DROP_PRIORITY.put(PENALTY_SAVED, 7);
        DROP_PRIORITY.put(PENALTY_MISSED, 7);
    }

    public static double gapSeconds(MatchEventType type) {
        return GAP_SECONDS.getOrDefault(type, PLAIN_GAP_SECONDS);
    }

    /** Whole game minutes that must pass after this event. Never less than 1: two events never share a minute. */
    public static int gapMinutes(MatchEventType type, double secondsPerMinute) {
        return Math.max(1, (int) Math.ceil(gapSeconds(type) / secondsPerMinute - 1e-9));
    }

    public static int dropPriority(MatchEventType type) {
        return DROP_PRIORITY.getOrDefault(type, KEEP);
    }

    private EventPacing() {}
}

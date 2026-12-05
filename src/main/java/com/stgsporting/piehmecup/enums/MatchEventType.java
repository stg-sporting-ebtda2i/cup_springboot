package com.stgsporting.piehmecup.enums;

import com.stgsporting.piehmecup.exceptions.UnknownMatchEventException;

import java.util.HashMap;
import java.util.Map;

public enum MatchEventType {
    // Match Lifecycle
    KICK_OFF(1, "Kick-off"),
    HALF_TIME(2, "Half-time"),
    SECOND_HALF_START(3, "Second Half Start"),
    FULL_TIME(4, "Full-time"),
    EXTRA_TIME_START(5, "Extra Time Start"),
    PENALTY_SHOOTOUT_START(6, "Penalty Shootout Start"),
    MATCH_SUSPENDED(7, "Match Suspended"),
    MATCH_ABANDONED(8, "Match Abandoned"),

    // Scoring
    GOAL(10, "Goal"),
    OWN_GOAL(11, "Own Goal"),
    PENALTY_SCORED(12, "Penalty Scored"),
    PENALTY_MISSED(13, "Penalty Missed"),
    PENALTY_SAVED(14, "Penalty Saved"),
    GOAL_DISALLOWED(15, "Goal Disallowed"),

    // Discipline & Roster
    YELLOW_CARD(20, "Yellow Card"),
    SECOND_YELLOW_CARD(21, "Second Yellow Card"),
    RED_CARD(22, "Red Card"),
    SUBSTITUTION(23, "Substitution"),
    INJURY(24, "Injury"),

    // Set Pieces & Gameplay
    FOUL(30, "Foul"),
    OFFSIDE(31, "Offside"),
    CORNER_KICK(32, "Corner Kick"),
    FREE_KICK(33, "Free Kick"),
    THROW_IN(34, "Throw-in"),
    GOAL_KICK(35, "Goal Kick"),
    SHOT_ON_TARGET(36, "Shot on Target"),
    SHOT_OFF_TARGET(37, "Shot off Target"),
    SHOT_BLOCKED(38, "Shot Blocked"),
    WOODWORK_HIT(39, "Woodwork Hit"),
    SAVE(40, "Save"),

    // VAR
    VAR_REVIEW(50, "VAR Review"),
    VAR_GOAL_AWARDED(51, "VAR Goal Awarded"),
    VAR_GOAL_DISALLOWED(52, "VAR Goal Disallowed"),
    VAR_PENALTY_AWARDED(53, "VAR Penalty Awarded"),
    VAR_PENALTY_CANCELLED(54, "VAR Penalty Cancelled"),
    VAR_CARD_UPGRADED(55, "VAR Card Upgraded");

    private final int code;
    private final String displayName;

    private static final Map<Integer, MatchEventType> BY_CODE = new HashMap<>();

    static {
        for (MatchEventType type : values()) {
            BY_CODE.put(type.code, type);
        }
    }

    MatchEventType(int code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public int getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isGoalEvent() {
        return this == GOAL || this == OWN_GOAL || this == PENALTY_SCORED;
    }

    public boolean isCardEvent() {
        return this == YELLOW_CARD || this == SECOND_YELLOW_CARD || this == RED_CARD;
    }

    public static MatchEventType fromCode(int code) {
        MatchEventType type = BY_CODE.get(code);
        if (type == null) {
            throw new UnknownMatchEventException("Unknown MatchEventType code: " + code);
        }
        return type;
    }
}


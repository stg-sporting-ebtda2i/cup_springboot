package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.config.MatchmakingConfig;

/** Every number that shapes a match. Change them here only, and bump ENGINE_VERSION when you do. */
public final class EngineTuning {

    public static final String ENGINE_VERSION = "3.0.0";

    // ---- Match length (game minutes). Callers may pass their own value within the bounds.
    public static final int DEFAULT_MAX_GAME_MINUTE = 90;
    public static final int MIN_MAX_GAME_MINUTE = 20;
    public static final int MAX_MAX_GAME_MINUTE = 120;

    // ---- Squads may have any number of players (at least 1). Each player short of a full
    // squad lowers every strength by this many rating points.
    public static final int FULL_SQUAD_SIZE = 11;
    public static final double MISSING_PLAYER_PENALTY = 3.0;

    // ---- Chances (these decide the score)
    public static final double CHANCE_PROB_PER_MINUTE = 0.16;
    public static final double BUILD_UP_SCALE = 16.0;
    public static final double FORM_SIGMA = 3.0;
    public static final double FORM_CAP = 6.0;
    public static final double REFERENCE_RATING = 75.0;
    public static final double FALLBACK_RATING = 40.0;

    public static final double P_BLOCKED = 0.18;
    public static final double BLOCK_SCALE = 26.0;
    public static final double P_OFF_TARGET = 0.38;
    public static final double OFF_TARGET_SCALE = 26.0;
    public static final double P_GOAL_ON_TARGET = 0.29;
    public static final double GOAL_SCALE = 24.0;

    public static final double SHOOTER_RATING_SCALE = 15.0;
    public static final double ASSIST_PROB = 0.75;

    // ---- Penalties
    public static final double PENALTY_PROB_PER_CHANCE = 0.02;
    public static final double P_PENALTY_SCORED = 0.78;
    public static final double PENALTY_SCALE = 25.0;
    public static final double P_PENALTY_SAVED_GIVEN_MISS = 0.5;

    // ---- COMMON events: expected several times in every match
    public static final double P_FOUL_PER_TEAM_MINUTE = 0.045;
    public static final double P_FREE_KICK_AFTER_FOUL = 0.50;
    public static final double P_FREE_KICK_SHOT = 0.10;
    public static final double P_YELLOW_GIVEN_FOUL = 0.27;
    public static final double P_CORNER_AFTER_BLOCK = 0.30;
    public static final double P_CORNER_AFTER_SAVE = 0.22;
    public static final double P_CORNER_SHOT = 0.12;
    public static final double P_GOAL_KICK_AFTER_OFF_TARGET = 0.65;
    public static final double P_OFFSIDE_PER_TEAM_MINUTE = 0.015;
    public static final double P_THROW_IN_PER_TEAM_MINUTE = 0.02;

    // ---- OCCASIONAL events: in a minority of matches
    public static final double P_WOODWORK_GIVEN_OFF_TARGET = 0.10;
    public static final double P_OFFSIDE_DISALLOWED = 0.03;          // a goal chalked off for offside
    public static final double P_YELLOW_BOX_FOUL = 0.30;             // foul that gives a penalty

    // ---- RARE events: in few matches
    public static final double P_RED_GIVEN_FOUL = 0.006;
    public static final double P_RED_BOX_FOUL = 0.03;
    public static final double P_OWN_GOAL = 0.025;                   // of goals from open play
    public static final double P_INJURY_PER_TEAM_MINUTE = 0.0007;    // the player leaves, there is no bench
    public static final double P_VAR_OVERTURN_OFFSIDE = 0.35;        // offside goal given after all
    public static final double P_VAR_GOAL_CHECK = 0.04;
    public static final double P_VAR_GOAL_DISALLOWED = 0.40;
    public static final double P_VAR_PENALTY_CHECK = 0.35;
    public static final double P_VAR_PENALTY_CANCELLED = 0.40;
    public static final double P_VAR_CARD_UPGRADE = 0.02;            // yellow becomes red

    public static final int MIN_ACTIVE_PLAYERS = 8;                  // below this nobody is sent off or injured

    // ---- Real-time pacing (see EventPacing for the per-event gaps)
    /** Real length of a standard match, used when the caller does not pass one. One game minute = 2 s. */
    public static final int DEFAULT_DURATION_SECONDS = MatchmakingConfig.MATCH_DEFAULT_TIME_IN_SECONDS;
    /** A game minute must last at least this long in real time, or the overlays cannot fit. */
    public static final double MIN_SECONDS_PER_GAME_MINUTE = 0.5;
    /** Flavour events are dropped until the required gaps use at most this share of a half. */
    public static final double PACING_FILL_RATIO = 0.85;
    /** 0 = events spread perfectly evenly over each half, 1 = they keep the timing the simulation gave them. */
    public static final double SPREAD_NATURAL_WEIGHT = 0.25;

    // ---- Special events (penalties, red cards, own goals, injuries, disallowed goals, VAR).
    // One dial for all of them: 1.0 is the base rates above, 0.5 is half as often, 2.0 twice as often.
    public static final double SPECIAL_EVENT_RATE = 0.8;

    static double special(double probability) {
        return Math.min(1.0, probability * SPECIAL_EVENT_RATE);
    }

    private EngineTuning() {}
}

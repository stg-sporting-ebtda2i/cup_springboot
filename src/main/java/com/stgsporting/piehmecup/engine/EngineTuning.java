package com.stgsporting.piehmecup.engine;

/** Every number that shapes a match. Change them here only, and bump ENGINE_VERSION when you do. */
public final class EngineTuning {

    public static final String ENGINE_VERSION = "1.2.0";

    // Squads may have any number of players (at least 1). Each player short of a full
    // squad lowers every strength by this many rating points, so a few star players
    // cannot beat a full squad just because averages ignore how many players there are.
    public static final int FULL_SQUAD_SIZE = 11;
    public static final double MISSING_PLAYER_PENALTY = 3.0;

    // Match shape
    public static final int MATCH_MINUTES = 90;
    public static final double CHANCE_PROB_PER_MINUTE = 0.17;
    public static final double BUILD_UP_SCALE = 16.0;

    // Per-match form: a random bonus or penalty (in rating points) applied to a whole team
    public static final double FORM_SIGMA = 3.0;
    public static final double FORM_CAP = 6.0;

    // Ratings
    public static final double REFERENCE_RATING = 75.0;
    public static final double FALLBACK_RATING = 40.0;

    // Shot outcomes (base probability, and how strongly rating differences move it)
    public static final double P_BLOCKED = 0.18;
    public static final double BLOCK_SCALE = 26.0;
    public static final double P_OFF_TARGET = 0.38;
    public static final double OFF_TARGET_SCALE = 26.0;
    public static final double P_GOAL_ON_TARGET = 0.27;
    public static final double GOAL_SCALE = 24.0;

    // Penalties
    public static final double PENALTY_PROB_PER_CHANCE = 0.02;
    public static final double P_PENALTY_SCORED = 0.78;
    public static final double PENALTY_SCALE = 25.0;
    public static final double P_PENALTY_SAVED_GIVEN_MISS = 0.6;

    // Who shoots and who assists
    public static final double SHOOTER_RATING_SCALE = 15.0;
    public static final double ASSIST_PROB = 0.75;

    // Discipline (per team, per minute)
    public static final double YELLOW_PROB = 0.012;
    public static final double RED_PROB = 0.0005;
    public static final int MIN_ACTIVE_PLAYERS = 8;

    private EngineTuning() {}
}

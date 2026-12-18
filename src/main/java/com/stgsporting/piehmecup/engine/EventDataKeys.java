package com.stgsporting.piehmecup.engine;

/** Keys used inside {@link SimulatedEvent#data()}. Keep these stable: the client reads them. */
public final class EventDataKeys {
    public static final String ASSIST_PLAYER_ID = "assistPlayerId";
    public static final String SHOOTER_ID = "shooterId";
    public static final String GOALKEEPER_ID = "goalkeeperId";
    public static final String FOULED_PLAYER_ID = "fouledPlayerId";

    /** Running score after this event: {"p1": 1, "p2": 0}. On goal events, HALF_TIME and FULL_TIME. */
    public static final String SCORE = "score";
    public static final String SCORE_P1 = "p1";
    public static final String SCORE_P2 = "p2";

    /** What a VAR_REVIEW is about: GOAL, PENALTY or CARD. */
    public static final String SUBJECT = "subject";
    /** Why: OFFSIDE, FOUL or HANDBALL (disallowed goals). */
    public static final String REASON = "reason";
    public static final String FROM = "from";
    public static final String TO = "to";
    /** true on a goal that a VAR check confirmed. */
    public static final String VAR_CHECKED = "varChecked";
    /** true on a foul inside the penalty area. */
    public static final String IN_BOX = "inBox";
    /** true on an injury: the player is off for the rest of the match (there is no bench). */
    public static final String LEAVES_PITCH = "leavesPitch";

    private EventDataKeys() {}
}

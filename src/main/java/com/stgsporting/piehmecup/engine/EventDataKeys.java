package com.stgsporting.piehmecup.engine;

/** Keys used inside {@link SimulatedEvent#data()}. Keep these stable: the client reads them. */
public final class EventDataKeys {
    public static final String ASSIST_PLAYER_ID = "assistPlayerId";
    public static final String SHOOTER_ID = "shooterId";
    public static final String GOALKEEPER_ID = "goalkeeperId";
    /** Running score after this event: {"p1": 1, "p2": 0}. Only on goal events. */
    public static final String SCORE = "score";
    public static final String SCORE_P1 = "p1";
    public static final String SCORE_P2 = "p2";

    private EventDataKeys() {}
}

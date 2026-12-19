package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;

/**
 * How long a match is, in game minutes and in real seconds. Together they fix how many real
 * seconds one game minute lasts, which the engine needs to leave enough time for every overlay.
 *
 * @param maxGameMinute   length in game minutes (FULL_TIME happens at this minute)
 * @param durationSeconds real length in seconds (the same value you store in Match.durationSeconds)
 */
public record MatchTiming(int maxGameMinute, int durationSeconds) {

    public MatchTiming {
        if (maxGameMinute < EngineTuning.MIN_MAX_GAME_MINUTE || maxGameMinute > EngineTuning.MAX_MAX_GAME_MINUTE)
            throw new IllegalArgumentException("maxGameMinute must be between "
                    + EngineTuning.MIN_MAX_GAME_MINUTE + " and " + EngineTuning.MAX_MAX_GAME_MINUTE);
        double spm = (double) durationSeconds / maxGameMinute;
        if (durationSeconds <= 0 || spm < EngineTuning.MIN_SECONDS_PER_GAME_MINUTE)
            throw new IllegalArgumentException("A game minute must last at least "
                    + EngineTuning.MIN_SECONDS_PER_GAME_MINUTE + " real seconds");
        int half = maxGameMinute / 2;
        int afterKickOff = EventPacing.gapMinutes(MatchEventType.KICK_OFF, spm);
        int afterHalfTime = EventPacing.gapMinutes(MatchEventType.HALF_TIME, spm);
        if (half - afterKickOff < 2 || maxGameMinute - half - afterHalfTime < 2)
            throw new IllegalArgumentException("The match is too short for its kick-off and half-time overlays");
    }

    /** 90 game minutes played in 3 real minutes. */
    public static MatchTiming standard() {
        return new MatchTiming(EngineTuning.DEFAULT_MAX_GAME_MINUTE, EngineTuning.DEFAULT_DURATION_SECONDS);
    }

    public double secondsPerMinute() {
        return (double) durationSeconds / maxGameMinute;
    }

    public int halfMinute() {
        return maxGameMinute / 2;
    }
}

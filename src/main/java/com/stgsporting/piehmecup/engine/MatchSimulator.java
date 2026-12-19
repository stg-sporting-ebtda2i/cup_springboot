package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.snapshots.SquadSnapshot;

/**
 * A pure function: two squads and a seed in, a result out. Must not touch the database,
 * the clock, or any other source of randomness.
 *
 * Every match starts with KICK_OFF (minute 0), has HALF_TIME at the half minute (maxGameMinute / 2),
 * and ends with FULL_TIME at maxGameMinute. Between them events are spread over the whole match,
 * never two in the same game minute, with enough real time after each one for its overlay.
 */
public interface MatchSimulator {

    /**
     * @param timing match length in game minutes and real seconds
     * @throws IllegalArgumentException if a squad is invalid
     */
    SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed, MatchTiming timing);

    default SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed) {
        return simulate(player1Squad, player2Squad, seed, MatchTiming.standard());
    }

    /** Store this in Match.engineVersion. Change it whenever the behavior changes. */
    String version();
}

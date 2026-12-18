package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.snapshots.SquadSnapshot;

/**
 * A pure function: two squads and a seed in, a result out. Must not touch the database,
 * the clock, or any other source of randomness.
 *
 * Every match starts with KICK_OFF (minute 0), has HALF_TIME and SECOND_HALF_START at the half
 * minute (maxGameMinute / 2), and ends with FULL_TIME at maxGameMinute.
 */
public interface MatchSimulator {

    /**
     * @param maxGameMinute match length in game minutes, between EngineTuning.MIN_MAX_GAME_MINUTE and MAX_MAX_GAME_MINUTE
     * @throws IllegalArgumentException if a squad or the length is invalid
     */
    SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed, int maxGameMinute);

    default SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed) {
        return simulate(player1Squad, player2Squad, seed, EngineTuning.DEFAULT_MAX_GAME_MINUTE);
    }

    /** Store this in Match.engineVersion. Change it whenever the behavior changes. */
    String version();
}

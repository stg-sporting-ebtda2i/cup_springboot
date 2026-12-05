package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.snapshots.SquadSnapshot;

/**
 * A pure function: two squads and a seed in, a result out. Must not touch the database,
 * the clock, or any other source of randomness.
 */
public interface MatchSimulator {

    /** @throws IllegalArgumentException if a squad is invalid */
    SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed);

    /** Store this in Match.engineVersion. Change it whenever the behavior changes. */
    String version();
}

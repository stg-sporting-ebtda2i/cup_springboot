package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.Positions;

import java.util.Locale;

/** Broad on-pitch role used by the engine, derived from {@link Positions}. */
public enum Role {
    GOALKEEPER,
    DEFENDER,
    MIDFIELDER,
    ATTACKER;

    /**
     * Exhaustive on purpose: if you add a constant to Positions, this switch stops compiling
     * until you decide which role the new position belongs to.
     */
    public static Role fromPosition(Positions position) {
        return switch (position) {
            case GK -> GOALKEEPER;
            case LB, CB, RB -> DEFENDER;
            case CM, CAM -> MIDFIELDER;
            case LW, ST, RW -> ATTACKER;
        };
    }

    /** Snapshots store the position as text; this turns it back into a role. */
    public static Role fromPosition(String position) {
        if (position == null)
            throw new IllegalArgumentException("Player position is missing");
        try {
            return fromPosition(Positions.valueOf(position.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown player position: " + position);
        }
    }
}

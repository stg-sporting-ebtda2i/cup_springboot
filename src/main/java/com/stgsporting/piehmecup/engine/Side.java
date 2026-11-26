package com.stgsporting.piehmecup.engine;

/** Which of the two players a simulated event belongs to. */
public enum Side {
    PLAYER1,
    PLAYER2;

    public Side opposite() {
        return this == PLAYER1 ? PLAYER2 : PLAYER1;
    }
}

package com.stgsporting.piehmecup.exceptions;

public class AlreadyHaveActiveMatch extends RuntimeException {
    public AlreadyHaveActiveMatch(String message) {
        super(message);
    }

    public AlreadyHaveActiveMatch() {
        super("You already have an active match running");
    }
}

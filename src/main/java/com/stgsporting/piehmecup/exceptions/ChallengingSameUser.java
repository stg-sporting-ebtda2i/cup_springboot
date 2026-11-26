package com.stgsporting.piehmecup.exceptions;

public class ChallengingSameUser extends RuntimeException {
    public ChallengingSameUser(String message) {
        super(message);
    }

    public ChallengingSameUser() {
        super("Cannot play against yourself");
    }
}

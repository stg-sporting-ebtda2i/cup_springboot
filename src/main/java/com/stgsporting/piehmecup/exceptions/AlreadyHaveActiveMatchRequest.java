package com.stgsporting.piehmecup.exceptions;

public class AlreadyHaveActiveMatchRequest extends RuntimeException {
    public AlreadyHaveActiveMatchRequest(String message) {
        super(message);
    }

    public AlreadyHaveActiveMatchRequest() {
        super("You have an already active match request");
    }
}

package com.stgsporting.piehmecup.exceptions;

public class MatchNotFoundException extends RuntimeException {
    public MatchNotFoundException(String message) {
        super(message);
    }
    public MatchNotFoundException() {super("Match not found");}
}

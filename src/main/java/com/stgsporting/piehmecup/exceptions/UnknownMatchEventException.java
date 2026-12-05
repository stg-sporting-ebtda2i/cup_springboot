package com.stgsporting.piehmecup.exceptions;

public class UnknownMatchEventException extends RuntimeException {
    public UnknownMatchEventException(String message) {
        super(message);
    }

    public UnknownMatchEventException() {
        super("Unknown Match Event Type");
    }
}

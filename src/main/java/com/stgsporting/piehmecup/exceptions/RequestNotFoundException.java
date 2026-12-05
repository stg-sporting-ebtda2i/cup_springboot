package com.stgsporting.piehmecup.exceptions;

public class RequestNotFoundException extends RuntimeException {
    public RequestNotFoundException(String message) {
        super(message);
    }

    public RequestNotFoundException() {super("Cannot load request :NotFound");}
}

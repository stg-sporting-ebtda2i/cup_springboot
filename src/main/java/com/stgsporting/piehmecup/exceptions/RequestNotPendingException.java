package com.stgsporting.piehmecup.exceptions;

public class RequestNotPendingException extends RuntimeException {
    public RequestNotPendingException(String message) {
        super(message);
    }
    public RequestNotPendingException() {super("Match request is no longer pending");}
}

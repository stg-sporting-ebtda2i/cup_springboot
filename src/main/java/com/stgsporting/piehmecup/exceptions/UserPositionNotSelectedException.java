package com.stgsporting.piehmecup.exceptions;

public class UserPositionNotSelectedException extends RuntimeException {
    public UserPositionNotSelectedException(String message) {
        super(message);
    }
    public UserPositionNotSelectedException() {super("Select a position before playing a match");}
}

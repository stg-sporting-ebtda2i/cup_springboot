package com.stgsporting.piehmecup.exceptions;

public class NotEnoughMatchQuota extends RuntimeException {
    public NotEnoughMatchQuota(String message) {
        super(message);
    }

    public NotEnoughMatchQuota() {
        super("You don't have enough quota to play a match");
    }
}

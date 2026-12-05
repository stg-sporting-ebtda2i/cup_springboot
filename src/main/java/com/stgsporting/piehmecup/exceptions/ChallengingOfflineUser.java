package com.stgsporting.piehmecup.exceptions;

public class ChallengingOfflineUser extends RuntimeException {
    public ChallengingOfflineUser(String message) {
        super(message);
    }

    public ChallengingOfflineUser() {super("Cannot challenge offline user");}
}

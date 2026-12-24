package com.ilyas.copilot.domain;

/** A requested action is not allowed in the ticket's current state. */
public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(String message) {
        super(message);
    }
}

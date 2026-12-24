package com.ilyas.copilot.ai;

/** The model could not give a usable answer; the message is retried, then dead-lettered. */
public class LlmException extends RuntimeException {

    public LlmException(String message) {
        super(message);
    }
}

package com.ilyas.copilot.ai;

/** The provider-specific part: send instructions and input, get the model's text back. */
public interface LlmClient {

    String complete(String instructions, String input);

    String model();
}

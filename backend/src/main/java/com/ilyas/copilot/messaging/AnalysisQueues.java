package com.ilyas.copilot.messaging;

public final class AnalysisQueues {

    public static final String EXCHANGE = "tickets";
    public static final String QUEUE = "ticket.analysis";
    public static final String ROUTING_KEY = "analysis.requested";
    public static final String DEAD_LETTER_EXCHANGE = "tickets.dlx";
    public static final String DEAD_LETTER_QUEUE = "ticket.analysis.dlq";

    private AnalysisQueues() {
    }
}

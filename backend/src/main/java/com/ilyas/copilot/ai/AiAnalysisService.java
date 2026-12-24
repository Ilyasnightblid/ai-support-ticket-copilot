package com.ilyas.copilot.ai;

/** Analyses one ticket. Implementations throw on failure so that the message is retried. */
public interface AiAnalysisService {

    AnalysisResult analyse(TicketText ticket);
}

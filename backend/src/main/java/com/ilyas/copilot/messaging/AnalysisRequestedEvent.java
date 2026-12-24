package com.ilyas.copilot.messaging;

import java.util.UUID;

/** Carries ids only: the consumer reads the ticket, so no personal data sits in the queue. */
public record AnalysisRequestedEvent(Long ticketId, UUID requestId) {
}

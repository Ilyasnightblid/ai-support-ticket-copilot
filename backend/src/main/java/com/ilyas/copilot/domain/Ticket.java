package com.ilyas.copilot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** A support ticket. Every state change goes through a method of this class. */
@Entity
@Table(name = "ticket")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id")
    private AppUser requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private AppUser assignee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.NEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisStatus analysisStatus = AnalysisStatus.PENDING;

    /** Identifies the latest analysis request; messages carrying an older id are ignored. */
    @Column(nullable = false)
    private UUID analysisRequestId = UUID.randomUUID();

    @Column(nullable = false)
    private Instant analysisRequestedAt = Instant.now();

    @OneToOne(mappedBy = "ticket", fetch = FetchType.LAZY)
    private TicketAnalysis analysis;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = createdAt;

    @Version
    private long version;

    protected Ticket() {
    }

    public Ticket(String title, String description, AppUser requester) {
        this.title = title;
        this.description = description;
        this.requester = requester;
    }

    /**
     * Marks the analysis as running. Returns false when the request is stale or already handled,
     * which makes redelivered messages harmless.
     */
    public boolean claimForAnalysis(UUID requestId) {
        boolean open = analysisStatus == AnalysisStatus.PENDING || analysisStatus == AnalysisStatus.RUNNING;
        if (!analysisRequestId.equals(requestId) || !open) {
            return false;
        }
        status = TicketStatus.ANALYSING;
        analysisStatus = AnalysisStatus.RUNNING;
        touch();
        return true;
    }

    /** Returns false if another delivery already completed or superseded this request. */
    public boolean completeAnalysis(UUID requestId) {
        if (!isRunning(requestId)) {
            return false;
        }
        status = TicketStatus.ANALYSED;
        analysisStatus = AnalysisStatus.DONE;
        touch();
        return true;
    }

    public boolean failAnalysis(UUID requestId) {
        boolean open = analysisStatus == AnalysisStatus.PENDING || analysisStatus == AnalysisStatus.RUNNING;
        if (!analysisRequestId.equals(requestId) || !open) {
            return false;
        }
        status = TicketStatus.NEW;
        analysisStatus = AnalysisStatus.FAILED;
        touch();
        return true;
    }

    public void requestReanalysis() {
        if (status != TicketStatus.ANALYSED && analysisStatus != AnalysisStatus.FAILED) {
            throw new InvalidTransitionException("Only an analysed or failed ticket can be analysed again");
        }
        if (status == TicketStatus.RESOLVED) {
            throw new InvalidTransitionException("A resolved ticket cannot be analysed again");
        }
        status = TicketStatus.NEW;
        analysisStatus = AnalysisStatus.PENDING;
        analysisRequestId = UUID.randomUUID();
        markRepublished();
        touch();
    }

    public void markRepublished() {
        analysisRequestedAt = Instant.now();
    }

    public void startWork(AppUser agent) {
        boolean failedAndUntouched = status == TicketStatus.NEW && analysisStatus == AnalysisStatus.FAILED;
        if (status != TicketStatus.ANALYSED && !failedAndUntouched) {
            throw new InvalidTransitionException("Work cannot start on a ticket in state " + status);
        }
        status = TicketStatus.IN_PROGRESS;
        if (assignee == null) {
            assignee = agent;
        }
        touch();
    }

    public void assignTo(AppUser agent) {
        if (status == TicketStatus.RESOLVED) {
            throw new InvalidTransitionException("A resolved ticket cannot be reassigned");
        }
        assignee = agent;
        touch();
    }

    public void requireReplyable() {
        if (status != TicketStatus.ANALYSED && status != TicketStatus.IN_PROGRESS) {
            throw new InvalidTransitionException("A reply cannot be written for a ticket in state " + status);
        }
    }

    public void resolve() {
        if (status != TicketStatus.IN_PROGRESS) {
            throw new InvalidTransitionException("Only a ticket in progress can be resolved");
        }
        status = TicketStatus.RESOLVED;
        touch();
    }

    private boolean isRunning(UUID requestId) {
        return analysisRequestId.equals(requestId) && analysisStatus == AnalysisStatus.RUNNING;
    }

    private void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public AppUser getRequester() {
        return requester;
    }

    public AppUser getAssignee() {
        return assignee;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public AnalysisStatus getAnalysisStatus() {
        return analysisStatus;
    }

    public UUID getAnalysisRequestId() {
        return analysisRequestId;
    }

    public TicketAnalysis getAnalysis() {
        return analysis;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

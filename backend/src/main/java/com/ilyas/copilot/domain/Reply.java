package com.ilyas.copilot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** The reply to a ticket: a draft until a human approves it, immutable afterwards. */
@Entity
@Table(name = "reply")
public class Reply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", unique = true)
    private Ticket ticket;

    /** What the analyser proposed, kept to measure how often humans change it. */
    @Column(length = 4000)
    private String aiDraft;

    @Column(nullable = false, length = 4000)
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private AppUser approvedBy;

    private Instant approvedAt;

    @Version
    private long version;

    protected Reply() {
    }

    public Reply(Ticket ticket) {
        this.ticket = ticket;
        this.content = "";
    }

    public void proposeDraft(String draft) {
        requireNotApproved();
        aiDraft = draft;
        content = draft;
    }

    public void edit(String newContent) {
        requireNotApproved();
        content = newContent;
    }

    public void approve(String finalContent, AppUser approver) {
        edit(finalContent);
        approvedBy = approver;
        approvedAt = Instant.now();
    }

    public boolean isApproved() {
        return approvedAt != null;
    }

    public boolean isEditedByHuman() {
        return aiDraft == null || !aiDraft.strip().equals(content.strip());
    }

    private void requireNotApproved() {
        if (isApproved()) {
            throw new InvalidTransitionException("An approved reply cannot be changed");
        }
    }

    public Ticket getTicket() {
        return ticket;
    }

    public String getContent() {
        return content;
    }

    public AppUser getApprovedBy() {
        return approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }
}

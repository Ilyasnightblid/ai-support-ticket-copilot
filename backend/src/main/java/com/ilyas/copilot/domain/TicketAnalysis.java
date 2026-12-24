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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "ticket_analysis")
public class TicketAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", unique = true)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Column(nullable = false, length = 600)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Team suggestedTeam;

    @Column(nullable = false, length = 100)
    private String analyser;

    @Column(nullable = false)
    private Instant analysedAt;

    protected TicketAnalysis() {
    }

    public TicketAnalysis(Ticket ticket) {
        this.ticket = ticket;
    }

    public void update(Category category, Priority priority, String summary, Team suggestedTeam, String analyser) {
        this.category = category;
        this.priority = priority;
        this.summary = summary;
        this.suggestedTeam = suggestedTeam;
        this.analyser = analyser;
        this.analysedAt = Instant.now();
    }

    public Category getCategory() {
        return category;
    }

    public Priority getPriority() {
        return priority;
    }

    public String getSummary() {
        return summary;
    }

    public Team getSuggestedTeam() {
        return suggestedTeam;
    }

    public String getAnalyser() {
        return analyser;
    }

    public Instant getAnalysedAt() {
        return analysedAt;
    }
}

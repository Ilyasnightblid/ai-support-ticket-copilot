package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Reply;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.domain.TicketAnalysis;
import com.ilyas.copilot.dto.AnalysisDto;
import com.ilyas.copilot.dto.ReplyDto;
import com.ilyas.copilot.dto.TicketDetailDto;
import com.ilyas.copilot.dto.TicketSummaryDto;
import com.ilyas.copilot.security.AuthUser;

/** The single place deciding what each role may see of a ticket. */
final class TicketMapper {

    private TicketMapper() {
    }

    static TicketSummaryDto summary(Ticket ticket, AuthUser viewer) {
        TicketAnalysis analysis = viewer.isStaff() ? ticket.getAnalysis() : null;
        return new TicketSummaryDto(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getStatus(),
                ticket.getAnalysisStatus(),
                analysis == null ? null : analysis.getCategory(),
                analysis == null ? null : analysis.getPriority(),
                analysis == null ? null : analysis.getSuggestedTeam(),
                ticket.getRequester().getFullName(),
                viewer.isStaff() ? name(ticket.getAssignee()) : null,
                ticket.getCreatedAt());
    }

    static TicketDetailDto detail(Ticket ticket, Reply reply, AuthUser viewer) {
        boolean staff = viewer.isStaff();
        AppUser assignee = staff ? ticket.getAssignee() : null;
        return new TicketDetailDto(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getAnalysisStatus(),
                ticket.getRequester().getFullName(),
                name(assignee),
                assignee == null ? null : assignee.getId(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                staff ? analysis(ticket.getAnalysis()) : null,
                reply(reply, staff));
    }

    private static AnalysisDto analysis(TicketAnalysis a) {
        return a == null ? null : new AnalysisDto(a.getCategory(), a.getPriority(), a.getSummary(),
                a.getSuggestedTeam(), a.getAnalyser(), a.getAnalysedAt());
    }

    private static ReplyDto reply(Reply reply, boolean staff) {
        if (reply == null || (!staff && !reply.isApproved())) {
            return null;
        }
        return new ReplyDto(reply.getContent(), reply.isApproved(), name(reply.getApprovedBy()),
                reply.getApprovedAt());
    }

    private static String name(AppUser user) {
        return user == null ? null : user.getFullName();
    }
}

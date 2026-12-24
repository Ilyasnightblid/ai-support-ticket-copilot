package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.domain.Reply;
import com.ilyas.copilot.dto.MetricsDto;
import com.ilyas.copilot.repo.ReplyRepository;
import com.ilyas.copilot.repo.TicketRepository;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MetricsService {

    private final TicketRepository tickets;
    private final ReplyRepository replies;

    public MetricsService(TicketRepository tickets, ReplyRepository replies) {
        this.tickets = tickets;
        this.replies = replies;
    }

    public MetricsDto metrics() {
        List<Reply> approved = replies.findByApprovedAtNotNull();
        OptionalDouble minutes = approved.stream()
                .mapToDouble(r -> Duration.between(r.getTicket().getCreatedAt(), r.getApprovedAt()).toSeconds() / 60.0)
                .average();
        return new MetricsDto(
                tickets.count(),
                toMap(tickets.countByStatus()),
                toMap(tickets.countByCategory()),
                toMap(tickets.countByPriority()),
                toMap(tickets.countByTeam()),
                tickets.countByAnalysisStatus(AnalysisStatus.FAILED),
                approved.size(),
                approved.stream().filter(r -> !r.isEditedByHuman()).count(),
                minutes.isPresent() ? minutes.getAsDouble() : null);
    }

    private static Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        rows.forEach(row -> result.put(row[0].toString(), (Long) row[1]));
        return result;
    }
}

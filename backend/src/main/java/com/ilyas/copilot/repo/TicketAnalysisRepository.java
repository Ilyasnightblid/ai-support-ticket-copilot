package com.ilyas.copilot.repo;

import com.ilyas.copilot.domain.TicketAnalysis;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketAnalysisRepository extends JpaRepository<TicketAnalysis, Long> {

    Optional<TicketAnalysis> findByTicketId(Long ticketId);
}

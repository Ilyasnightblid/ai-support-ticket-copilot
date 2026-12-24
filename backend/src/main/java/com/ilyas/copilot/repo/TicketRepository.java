package com.ilyas.copilot.repo;

import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.domain.Ticket;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"requester", "assignee", "analysis"})
    Page<Ticket> findAll(Specification<Ticket> specification, Pageable pageable);

    List<Ticket> findByAnalysisStatusInAndAnalysisRequestedAtBefore(Collection<AnalysisStatus> statuses, Instant before);

    @Query("select t.status, count(t) from Ticket t group by t.status")
    List<Object[]> countByStatus();

    @Query("select a.category, count(a) from TicketAnalysis a group by a.category")
    List<Object[]> countByCategory();

    @Query("select a.priority, count(a) from TicketAnalysis a group by a.priority")
    List<Object[]> countByPriority();

    @Query("select a.suggestedTeam, count(a) from TicketAnalysis a group by a.suggestedTeam")
    List<Object[]> countByTeam();

    long countByAnalysisStatus(AnalysisStatus status);
}

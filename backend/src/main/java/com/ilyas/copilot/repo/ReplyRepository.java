package com.ilyas.copilot.repo;

import com.ilyas.copilot.domain.Reply;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplyRepository extends JpaRepository<Reply, Long> {

    Optional<Reply> findByTicketId(Long ticketId);

    @EntityGraph(attributePaths = "ticket")
    List<Reply> findByApprovedAtNotNull();
}

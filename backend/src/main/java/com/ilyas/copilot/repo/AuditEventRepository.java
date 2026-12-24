package com.ilyas.copilot.repo;

import com.ilyas.copilot.domain.AuditEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    List<AuditEvent> findByTicketIdOrderById(Long ticketId);
}

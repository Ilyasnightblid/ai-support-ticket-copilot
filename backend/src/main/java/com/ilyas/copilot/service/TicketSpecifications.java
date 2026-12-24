package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.dto.TicketFilter;
import com.ilyas.copilot.security.AuthUser;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

final class TicketSpecifications {

    private TicketSpecifications() {
    }

    static Specification<Ticket> visibleTo(AuthUser user, TicketFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (filter.status() != null) {
                where.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.q() != null && !filter.q().isBlank()) {
                String pattern = "%" + escapeLike(filter.q().strip().toLowerCase(Locale.ROOT)) + "%";
                where.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\')));
            }
            if (!user.isStaff()) {
                // Analysis filters are ignored here: they would leak the analysis to the requester.
                where.add(cb.equal(root.get("requester").get("id"), user.id()));
            } else {
                if (filter.category() != null) {
                    where.add(cb.equal(root.join("analysis", JoinType.LEFT).get("category"), filter.category()));
                }
                if (filter.priority() != null) {
                    where.add(cb.equal(root.join("analysis", JoinType.LEFT).get("priority"), filter.priority()));
                }
                if (filter.assignedToMe()) {
                    where.add(cb.equal(root.get("assignee").get("id"), user.id()));
                }
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

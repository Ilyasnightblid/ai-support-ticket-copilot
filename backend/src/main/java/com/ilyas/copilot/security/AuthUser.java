package com.ilyas.copilot.security;

import com.ilyas.copilot.domain.Role;

/** The authenticated principal. */
public record AuthUser(Long id, String email, Role role) {

    public boolean isStaff() {
        return role != Role.REQUESTER;
    }
}

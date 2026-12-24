package com.ilyas.copilot.support;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.security.AuthUser;
import org.springframework.test.util.ReflectionTestUtils;

public final class Fixtures {

    private Fixtures() {
    }

    public static AppUser user(long id, Role role) {
        AppUser user = new AppUser("user" + id + "@test.local", "hash", "User " + id, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Ticket ticket(long id, AppUser requester) {
        Ticket ticket = new Ticket("VPN down", "The VPN is down for me", requester);
        ReflectionTestUtils.setField(ticket, "id", id);
        return ticket;
    }

    public static AuthUser principal(AppUser user) {
        return new AuthUser(user.getId(), user.getEmail(), user.getRole());
    }
}

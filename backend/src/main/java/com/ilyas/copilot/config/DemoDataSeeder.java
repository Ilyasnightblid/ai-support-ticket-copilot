package com.ilyas.copilot.config;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.dto.CreateTicketRequest;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.security.AuthUser;
import com.ilyas.copilot.service.TicketService;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates demo accounts and tickets on an empty database. Tickets go through the real async flow. */
@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TicketService tickets;
    private final DemoProperties properties;

    public DemoDataSeeder(AppUserRepository users, PasswordEncoder passwordEncoder, TicketService tickets,
            DemoProperties properties) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tickets = tickets;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.password() == null || properties.password().length() < 8) {
            throw new IllegalStateException("DEMO_PASSWORD of at least 8 characters is required with demo data");
        }
        if (users.count() > 0) {
            return;
        }
        create("admin@demo.local", "Amina Admin", Role.ADMIN);
        create("agent@demo.local", "Adam Agent", Role.AGENT);
        AppUser lea = create("requester@demo.local", "Lea Martin", Role.REQUESTER);
        AppUser karim = create("requester2@demo.local", "Karim Benali", Role.REQUESTER);

        List.of(
                new CreateTicketRequest("Cannot log in after password reset",
                        "I reset my password this morning and now the login page says my account is locked. "
                                + "I have a client meeting at noon and I need access urgently."),
                new CreateTicketRequest("Charged twice for the March invoice",
                        "Our card was debited twice for the same invoice. Please refund the duplicate payment."),
                new CreateTicketRequest("Production dashboard is down for everyone",
                        "Since 9am the dashboard returns a 500 error for all users. The whole team is blocked."),
                new CreateTicketRequest("VPN keeps disconnecting",
                        "The VPN drops every few minutes when I work from home. Wifi itself is fine."))
                .forEach(request -> tickets.create(principal(lea), request));
        List.of(
                new CreateTicketRequest("Laptop screen flickers",
                        "The screen of my laptop flickers when it is plugged into the docking station."),
                new CreateTicketRequest("Suggestion: dark mode",
                        "It would be nice to have a dark mode in the reporting tool. No rush at all."))
                .forEach(request -> tickets.create(principal(karim), request));
    }

    private AppUser create(String email, String name, Role role) {
        return users.save(new AppUser(email, passwordEncoder.encode(properties.password()), name, role));
    }

    private static AuthUser principal(AppUser user) {
        return new AuthUser(user.getId(), user.getEmail(), user.getRole());
    }
}

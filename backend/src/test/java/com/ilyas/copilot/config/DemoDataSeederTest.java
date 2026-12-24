package com.ilyas.copilot.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class DemoDataSeederTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TicketService tickets = mock(TicketService.class);

    @Test
    void seedsAccountsAndTicketsOnAnEmptyDatabase() {
        when(encoder.encode(any())).thenReturn("hash");
        when(users.save(any())).thenAnswer(call -> {
            AppUser user = call.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 1L);
            return user;
        });

        seeder("long-enough").run(null);

        verify(users, times(4)).save(any());
        verify(tickets, times(6)).create(any(), any());
    }

    @Test
    void leavesAnExistingDatabaseAlone() {
        when(users.count()).thenReturn(1L);

        seeder("long-enough").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void refusesToSeedWithoutAPassword() {
        assertThatThrownBy(() -> seeder("").run(null)).isInstanceOf(IllegalStateException.class);
    }

    private DemoDataSeeder seeder(String password) {
        return new DemoDataSeeder(users, encoder, tickets, new DemoProperties(true, password));
    }
}

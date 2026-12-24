package com.ilyas.copilot.service;

import static com.ilyas.copilot.support.Fixtures.principal;
import static com.ilyas.copilot.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ilyas.copilot.config.JwtProperties;
import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.dto.CreateUserRequest;
import com.ilyas.copilot.dto.LoginRequest;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.security.JwtService;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AccountServicesTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JwtService jwt = new JwtService(new JwtProperties("", Duration.ofMinutes(5)));
    private final AuthService auth = new AuthService(users, encoder, jwt);
    private final UserService userService = new UserService(users, encoder, mock(AuditService.class));

    @Test
    void issuesATokenForTheRightPassword() {
        AppUser lea = account("correct horse", true);
        when(users.findByEmailIgnoreCase(lea.getEmail())).thenReturn(Optional.of(lea));

        String token = auth.login(new LoginRequest(lea.getEmail(), "correct horse")).token();

        assertThat(jwt.verify(token)).contains(5L);
    }

    @Test
    void givesTheSameErrorForEveryFailure() {
        AppUser disabled = account("correct horse", false);
        when(users.findByEmailIgnoreCase(disabled.getEmail())).thenReturn(Optional.of(disabled));

        for (LoginRequest attempt : new LoginRequest[] {
                new LoginRequest(disabled.getEmail(), "correct horse"),
                new LoginRequest(disabled.getEmail(), "wrong"),
                new LoginRequest("nobody@test.local", "correct horse")}) {
            assertThatThrownBy(() -> auth.login(attempt)).isInstanceOf(BadCredentialsException.class);
        }
    }

    @Test
    void storesOnlyAHashOfANewPassword() {
        var saved = new AppUser[1];
        when(users.save(any())).thenAnswer(call -> saved[0] = call.getArgument(0));

        userService.create(principal(user(1, Role.ADMIN)),
                new CreateUserRequest("New@Test.local", "New Agent", "correct horse", Role.AGENT));

        assertThat(saved[0].getEmail()).isEqualTo("new@test.local");
        assertThat(encoder.matches("correct horse", saved[0].getPasswordHash())).isTrue();
    }

    @Test
    void refusesADuplicateEmailAndSelfDisabling() {
        AppUser admin = user(1, Role.ADMIN);
        when(users.existsByEmailIgnoreCase("taken@test.local")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(principal(admin),
                new CreateUserRequest("taken@test.local", "X", "correct horse", Role.AGENT)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> userService.setEnabled(principal(admin), 1L, false))
                .isInstanceOf(ConflictException.class);
    }

    private AppUser account(String password, boolean enabled) {
        AppUser user = new AppUser("lea@test.local", encoder.encode(password), "Lea", Role.REQUESTER);
        ReflectionTestUtils.setField(user, "id", 5L);
        user.setEnabled(enabled);
        return user;
    }
}

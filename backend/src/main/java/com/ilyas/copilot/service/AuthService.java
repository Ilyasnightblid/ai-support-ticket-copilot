package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.dto.LoginRequest;
import com.ilyas.copilot.dto.LoginResponse;
import com.ilyas.copilot.dto.UserDto;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Compared against when the email is unknown, so both failures take the same time. */
    private final String dummyHash;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("unknown-account");
    }

    public LoginResponse login(LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email()).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches || !user.isEnabled()) {
            throw new BadCredentialsException();
        }
        return new LoginResponse(jwtService.issue(user.getId()), UserDto.from(user));
    }
}

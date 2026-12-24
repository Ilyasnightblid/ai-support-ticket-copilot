package com.ilyas.copilot.web;

import com.ilyas.copilot.dto.CreateUserRequest;
import com.ilyas.copilot.dto.EnabledRequest;
import com.ilyas.copilot.dto.UserDto;
import com.ilyas.copilot.security.AuthUser;
import com.ilyas.copilot.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Access rules for these paths are in {@code SecurityConfig}. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public List<UserDto> all() {
        return users.all();
    }

    @GetMapping("/staff")
    public List<UserDto> staff() {
        return users.staff();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@AuthenticationPrincipal AuthUser admin, @Valid @RequestBody CreateUserRequest request) {
        return users.create(admin, request);
    }

    @PutMapping("/{id}/enabled")
    public UserDto setEnabled(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
            @Valid @RequestBody EnabledRequest request) {
        return users.setEnabled(admin, id, request.enabled());
    }
}

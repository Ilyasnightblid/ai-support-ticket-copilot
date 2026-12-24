package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Role;

public record UserDto(Long id, String email, String fullName, Role role, boolean enabled) {

    public static UserDto from(AppUser user) {
        return new UserDto(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.isEnabled());
    }
}

package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.dto.CreateUserRequest;
import com.ilyas.copilot.dto.UserDto;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.security.AuthUser;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder, AuditService audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public UserDto get(Long id) {
        return UserDto.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<UserDto> all() {
        return users.findAll(Sort.by("id")).stream().map(UserDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<UserDto> staff() {
        return users.findAll(Sort.by("fullName")).stream()
                .filter(u -> u.isStaff() && u.isEnabled())
                .map(UserDto::from)
                .toList();
    }

    public UserDto create(AuthUser admin, CreateUserRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with this email already exists");
        }
        AppUser user = users.save(new AppUser(email, passwordEncoder.encode(request.password()),
                request.fullName(), request.role()));
        audit.record(null, admin.email(), AuditAction.USER_CREATED, email + " as " + request.role());
        return UserDto.from(user);
    }

    public UserDto setEnabled(AuthUser admin, Long id, boolean enabled) {
        if (admin.id().equals(id) && !enabled) {
            throw new ConflictException("You cannot disable your own account");
        }
        AppUser user = find(id);
        user.setEnabled(enabled);
        audit.record(null, admin.email(), enabled ? AuditAction.USER_ENABLED : AuditAction.USER_DISABLED,
                user.getEmail());
        return UserDto.from(user);
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }
}

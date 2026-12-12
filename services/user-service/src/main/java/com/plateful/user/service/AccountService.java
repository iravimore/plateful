package com.plateful.user.service;

import com.plateful.user.model.Role;
import com.plateful.user.model.User;
import com.plateful.user.repo.UserRepository;
import com.plateful.user.web.Dtos.AdminCreateUser;
import com.plateful.user.web.Dtos.AuthResponse;
import com.plateful.user.web.Dtos.LoginRequest;
import com.plateful.user.web.Dtos.ProfileUpdate;
import com.plateful.user.web.Dtos.RegisterRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AccountService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AccountService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Self sign-up is limited to customers and delivery partners; restaurant and admin accounts are created by an admin.
        Role role = "DELIVERY".equalsIgnoreCase(request.role()) ? Role.DELIVERY : Role.CUSTOMER;
        User user = create(request.name(), request.email(), request.password(), request.phone(), role);
        return new AuthResponse(jwt.issue(user), user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(found -> encoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect email or password"));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been deactivated");
        }
        return new AuthResponse(jwt.issue(user), user);
    }

    @Transactional(readOnly = true)
    public User get(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @Transactional
    public User updateProfile(Long id, ProfileUpdate update) {
        User user = get(id);
        user.setName(update.name().trim());
        user.setPhone(update.phone());
        return user;
    }

    @Transactional(readOnly = true)
    public List<User> list(String role) {
        if (role == null || role.isBlank()) {
            return users.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id"));
        }
        return users.findByRoleOrderByIdDesc(parseRole(role));
    }

    @Transactional
    public User setActive(Long id, boolean active) {
        User user = get(id);
        if (user.getRole() == Role.ADMIN && !active) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Admin accounts can't be deactivated");
        }
        user.setActive(active);
        return user;
    }

    @Transactional
    public User createByAdmin(AdminCreateUser request) {
        return create(request.name(), request.email(), request.password(), request.phone(), parseRole(request.role()));
    }

    private User create(String name, String email, String password, String phone, Role role) {
        String cleanEmail = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        User user = new User();
        user.setName(name.trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(encoder.encode(password));
        user.setPhone(phone);
        user.setRole(role);
        return users.save(user);
    }

    private Role parseRole(String value) {
        try {
            return Role.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role: " + value);
        }
    }
}

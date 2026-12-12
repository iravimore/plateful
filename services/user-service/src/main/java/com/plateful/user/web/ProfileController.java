package com.plateful.user.web;

import com.plateful.user.model.User;
import com.plateful.user.service.AccountService;
import com.plateful.user.web.Dtos.ProfileUpdate;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class ProfileController {

    private final AccountService accounts;

    public ProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/me")
    public User me(@RequestHeader("X-User-Id") Long userId) {
        return accounts.get(userId);
    }

    @PutMapping("/me")
    public User update(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody ProfileUpdate update) {
        return accounts.updateProfile(userId, update);
    }
}

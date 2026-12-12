package com.plateful.user.web;

import com.plateful.user.model.User;
import com.plateful.user.service.AccountService;
import com.plateful.user.web.Dtos.AdminCreateUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AccountService accounts;

    public AdminUserController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public List<User> list(@RequestParam(required = false) String role) {
        return accounts.list(role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User create(@Valid @RequestBody AdminCreateUser request) {
        return accounts.createByAdmin(request);
    }

    @PatchMapping("/{id}/active")
    public User setActive(@PathVariable Long id, @RequestParam boolean value) {
        return accounts.setActive(id, value);
    }
}

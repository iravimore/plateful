package com.plateful.user.web;

import com.plateful.user.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Name is required") @Size(max = 80, message = "Name is too long") String name,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 60, message = "Password must be 6 to 60 characters") String password,
            @Pattern(regexp = "\\d{10}", message = "Enter a 10-digit phone number") String phone,
            String role) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record ProfileUpdate(
            @NotBlank(message = "Name is required") @Size(max = 80, message = "Name is too long") String name,
            @Pattern(regexp = "\\d{10}", message = "Enter a 10-digit phone number") String phone) {
    }

    public record AdminCreateUser(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 60, message = "Password must be 6 to 60 characters") String password,
            @Pattern(regexp = "\\d{10}", message = "Enter a 10-digit phone number") String phone,
            @NotBlank(message = "Role is required") String role) {
    }

    public record AuthResponse(String token, User user) {
    }
}

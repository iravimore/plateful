package com.plateful.user.config;

import com.plateful.user.model.Role;
import com.plateful.user.model.User;
import com.plateful.user.repo.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Creates the first set of accounts on an empty database: one admin, a handful of customers,
 * one owner login per seeded restaurant (owner01 is the first restaurant, and so on) and a few riders.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final String[] FIRST = {"Aarav", "Vivaan", "Ishaan", "Kabir", "Rohan", "Arjun", "Karthik", "Ananya",
            "Diya", "Meera", "Priya", "Sneha", "Kavya", "Riya", "Nikhil", "Siddharth", "Harini", "Lakshmi", "Farhan",
            "Imran", "Zoya", "Fatima", "Gurpreet", "Deepak", "Suresh", "Ramesh", "Geeta", "Pooja", "Neha", "Varun"};
    private static final String[] LAST = {"Sharma", "Iyer", "Nair", "Reddy", "Gowda", "Rao", "Menon", "Patel", "Khan",
            "Singh", "Das", "Kulkarni", "Shetty", "Joshi", "Bhat", "Pillai"};
    private static final String[] RIDERS = {"Ravi Kumar", "Mohammed Irfan", "Suresh Babu", "Manjunath Gowda",
            "Anil Yadav", "Pradeep Naik"};

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        List<User> batch = new ArrayList<>();
        String adminHash = encoder.encode("Admin@123");
        String customerHash = encoder.encode("Customer@123");
        String ownerHash = encoder.encode("Owner@123");
        String riderHash = encoder.encode("Rider@123");

        batch.add(build("Plateful Admin", "admin@plateful.in", "9800000001", Role.ADMIN, adminHash));

        Set<String> taken = new HashSet<>();
        for (int i = 0; i < 14; i++) {
            String first = FIRST[(i + 7) % FIRST.length];
            String last = LAST[(i * 3 + 1) % LAST.length];
            String email = (first + "." + last).toLowerCase() + "@example.com";
            if (!taken.add(email)) {
                email = (first + "." + last + i).toLowerCase() + "@example.com";
            }
            batch.add(build(first + " " + last, email, phone(i + 20), Role.CUSTOMER, customerHash));
        }

        for (int i = 0; i < 42; i++) {
            String name = FIRST[i % FIRST.length] + " " + LAST[(i * 5 + 3) % LAST.length];
            batch.add(build(name, String.format("owner%02d@plateful.in", i + 1), phone(i + 50), Role.RESTAURANT, ownerHash));
        }

        for (int i = 0; i < RIDERS.length; i++) {
            batch.add(build(RIDERS[i], "rider" + (i + 1) + "@plateful.in", phone(i + 100), Role.DELIVERY, riderHash));
        }
        users.saveAll(batch);
    }

    private User build(String name, String email, String phone, Role role, String hash) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(role);
        user.setPasswordHash(hash);
        return user;
    }

    private String phone(int n) {
        return "98450" + String.format("%05d", 10000 + n * 137);
    }
}

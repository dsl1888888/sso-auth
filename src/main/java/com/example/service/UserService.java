package com.example.service;

import com.example.model.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class UserService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    // In-memory user storage (replace with database in production)
    private final Map<String, User> users = new HashMap<>();

    public UserService() {
        // Initialize with sample users
        users.put("admin", new User(1L, "admin", "admin@example.com", 
            passwordEncoder.encode("admin123"), "ADMIN", true));
        users.put("user", new User(2L, "user", "user@example.com", 
            passwordEncoder.encode("user123"), "USER", true));
    }

    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }

    public boolean validatePassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public User registerUser(String username, String email, String password, String role) {
        if (users.containsKey(username)) {
            throw new RuntimeException("Username already exists");
        }
        User user = new User(username, email, passwordEncoder.encode(password), role);
        user.setId((long) (users.size() + 1));
        users.put(username, user);
        return user;
    }

    public void deleteUser(String username) {
        users.remove(username);
    }
}

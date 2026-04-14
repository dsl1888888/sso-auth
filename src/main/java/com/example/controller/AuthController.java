package com.example.controller;

import com.example.dto.LoginRequest;
import com.example.dto.LoginResponse;
import com.example.model.AuthToken;
import com.example.model.User;
import com.example.security.JwtTokenProvider;
import com.example.service.TokenService;
import com.example.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final TokenService tokenService;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Login endpoint
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest loginRequest) {
        Optional<User> userOpt = userService.findByUsername(loginRequest.getUsername());

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, "User not found", null));
        }

        User user = userOpt.get();

        if (!Boolean.TRUE.equals(user.getActive())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new LoginResponse(false, "User account is inactive", null));
        }

        if (!userService.validatePassword(loginRequest.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, "Invalid password", null));
        }

        AuthToken authToken = tokenService.createAndSaveToken(user);
        return ResponseEntity.ok(new LoginResponse(true, "Login successful", authToken));
    }

    /**
     * Verify access token
     */
    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyToken(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        Map<String, Object> response = new HashMap<>();
        String token = extractBearerToken(authHeader);

        if (token == null) {
            response.put("valid", false);
            response.put("message", "Missing or invalid Authorization header");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        String username = extractUsernameFromToken(token);
        if (username == null) {
            response.put("valid", false);
            response.put("message", "Invalid token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        if (!tokenService.verifyAccessToken(username, token)) {
            response.put("valid", false);
            response.put("message", "Token not found, invalid, or expired");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        User user = tokenService.getUserSession(username);
        if (user == null) {
            response.put("valid", false);
            response.put("message", "User session not found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("valid", true);
        response.put("username", user.getUsername());
        response.put("role", user.getRole());
        response.put("email", user.getEmail());

        return ResponseEntity.ok(response);
    }

    /**
     * Logout endpoint
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        Map<String, String> response = new HashMap<>();
        String token = extractBearerToken(authHeader);

        if (token == null) {
            response.put("message", "Missing or invalid Authorization header");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        String username = extractUsernameFromToken(token);
        if (username == null) {
            response.put("message", "Invalid token");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        tokenService.invalidateToken(username);
        response.put("message", "Logout successful");
        return ResponseEntity.ok(response);
    }

    /**
     * Refresh token endpoint
     * Use refresh token in Authorization: Bearer <refresh_token>
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String refreshToken = extractBearerToken(authHeader);

        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, "Invalid Authorization header", null));
        }

        AuthToken newAuthToken = tokenService.refreshToken(refreshToken);
        if (newAuthToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, "Failed to refresh token", null));
        }

        return ResponseEntity.ok(new LoginResponse(true, "Token refreshed", newAuthToken));
    }

    /**
     * Get current user info
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        Map<String, Object> response = new HashMap<>();
        String token = extractBearerToken(authHeader);

        if (token == null) {
            response.put("error", "Unauthorized");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        String username = extractUsernameFromToken(token);
        if (username == null || !tokenService.verifyAccessToken(username, token)) {
            response.put("error", "Unauthorized");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        User user = tokenService.getUserSession(username);
        if (user == null) {
            response.put("error", "User session not found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("id", user.getId());
        response.put("username", user.getUsername());
        response.put("email", user.getEmail());
        response.put("role", user.getRole());

        return ResponseEntity.ok(response);
    }

    /**
     * Extract Bearer token from Authorization header
     */
    private String extractBearerToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return authHeader.substring(7).trim();
    }

    /**
     * Extract username from JWT
     */
    private String extractUsernameFromToken(String token) {
        try {
            if (!jwtTokenProvider.validateToken(token)) {
                return null;
            }
            return jwtTokenProvider.getUsernameFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }
}
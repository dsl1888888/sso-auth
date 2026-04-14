package com.example.service;

import com.example.model.AuthToken;
import com.example.model.User;
import com.example.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JwtTokenProvider jwtTokenProvider;

    private static final String TOKEN_PREFIX = "sso:token:";
    private static final String REFRESH_TOKEN_PREFIX = "sso:refresh:";
    private static final String USER_SESSION_PREFIX = "sso:user:";

    /**
     * Create and save access token + refresh token
     */
    public AuthToken createAndSaveToken(User user) {
        String username = user.getUsername();
        String role = user.getRole();

        String accessToken = jwtTokenProvider.generateAccessToken(username, role);
        String refreshToken = jwtTokenProvider.generateRefreshToken(username);

        long accessExpirationMs = jwtTokenProvider.getAccessTokenExpirationTime();
        long refreshExpirationMs = jwtTokenProvider.getRefreshTokenExpirationTime();

        AuthToken authToken = new AuthToken(
                accessToken,
                refreshToken,
                username,
                role,
                accessExpirationMs,
                System.currentTimeMillis()
        );

        saveTokenToRedis(username, accessToken, accessExpirationMs);
        saveRefreshTokenToRedis(username, refreshToken, refreshExpirationMs);
        saveUserSession(user, refreshExpirationMs);

        return authToken;
    }

    /**
     * Save access token to Redis
     */
    private void saveTokenToRedis(String username, String token, long expirationMs) {
        redisTemplate.opsForValue().set(TOKEN_PREFIX + username, token, expirationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Save refresh token to Redis
     */
    private void saveRefreshTokenToRedis(String username, String refreshToken, long expirationMs) {
        redisTemplate.opsForValue().set(REFRESH_TOKEN_PREFIX + username, refreshToken, expirationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Save user session to Redis
     */
    private void saveUserSession(User user, long expirationMs) {
        redisTemplate.opsForValue().set(USER_SESSION_PREFIX + user.getUsername(), user, expirationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Verify access token both in JWT and Redis
     */
    public boolean verifyAccessToken(String username, String token) {
        if (token == null || username == null) {
            return false;
        }

        if (!jwtTokenProvider.validateAccessToken(token)) {
            return false;
        }

        String tokenUsername = jwtTokenProvider.getUsernameFromToken(token);
        if (!username.equals(tokenUsername)) {
            return false;
        }

        Object storedToken = redisTemplate.opsForValue().get(TOKEN_PREFIX + username);
        return storedToken != null && token.equals(storedToken.toString());
    }

    /**
     * Verify refresh token both in JWT and Redis
     */
    public boolean verifyRefreshToken(String username, String refreshToken) {
        if (refreshToken == null || username == null) {
            return false;
        }

        if (!jwtTokenProvider.validateRefreshToken(refreshToken)) {
            return false;
        }

        String tokenUsername = jwtTokenProvider.getUsernameFromToken(refreshToken);
        if (!username.equals(tokenUsername)) {
            return false;
        }

        Object storedRefreshToken = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + username);
        return storedRefreshToken != null && refreshToken.equals(storedRefreshToken.toString());
    }

    /**
     * Get access token from Redis
     */
    public String getToken(String username) {
        Object token = redisTemplate.opsForValue().get(TOKEN_PREFIX + username);
        return token != null ? token.toString() : null;
    }

    /**
     * Get refresh token from Redis
     */
    public String getRefreshToken(String username) {
        Object refreshToken = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + username);
        return refreshToken != null ? refreshToken.toString() : null;
    }

    /**
     * Get user session from Redis
     */
    public User getUserSession(String username) {
        Object session = redisTemplate.opsForValue().get(USER_SESSION_PREFIX + username);
        return session instanceof User ? (User) session : null;
    }

    /**
     * Logout / invalidate all tokens of user
     */
    public void invalidateToken(String username) {
        redisTemplate.delete(TOKEN_PREFIX + username);
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + username);
        redisTemplate.delete(USER_SESSION_PREFIX + username);
    }

    /**
     * Refresh by refresh token, not only by username
     */
    public AuthToken refreshToken(String refreshToken) {
        if (refreshToken == null || !jwtTokenProvider.validateRefreshToken(refreshToken)) {
            return null;
        }

        String username = jwtTokenProvider.getUsernameFromToken(refreshToken);

        if (!verifyRefreshToken(username, refreshToken)) {
            return null;
        }

        User user = getUserSession(username);
        if (user == null) {
            return null;
        }

        invalidateToken(username);
        return createAndSaveToken(user);
    }

    /**
     * Check whether current access token is valid
     */
    public boolean isTokenValid(String username) {
        String token = getToken(username);
        return verifyAccessToken(username, token);
    }
}
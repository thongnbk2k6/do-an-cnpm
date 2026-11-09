package com.example.backend.service;

import com.example.backend.dto.AuthResponse;
import com.example.backend.dto.UserResponse;
import com.example.backend.entity.RefreshToken;
import com.example.backend.entity.User;
import com.example.backend.repository.RefreshTokenRepository;
import com.example.backend.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RefreshTokenService {
    private final RefreshTokenRepository repository;
    private final JwtService jwtService;
    private final long expirationSeconds;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository, JwtService jwtService,
            @Value("${app.auth.refresh-token-expiration-seconds:604800}") long expirationSeconds) {
        this.repository = repository;
        this.jwtService = jwtService;
        this.expirationSeconds = expirationSeconds;
    }

    // Called within the login or refresh transaction.
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(new RefreshToken(UUID.randomUUID(), user, hash(token),
                Instant.now().plusSeconds(expirationSeconds)));
        return token;
    }

    @Transactional
    public AuthResponse rotate(String token) {
        RefreshToken stored = repository.findByTokenHashForUpdate(hash(token))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token không hợp lệ"));
        if (stored.isRevoked() || !stored.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token không hợp lệ");
        }
        stored.revoke();
        User user = stored.getUser();
        String next = create(user);
        return new AuthResponse(jwtService.generateAccessToken(user), next, jwtService.getExpirationSeconds(),
                new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole()));
    }

    @Transactional
    public void logout(String token) {
        repository.findByTokenHashForUpdate(hash(token)).ifPresent(RefreshToken::revoke);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}

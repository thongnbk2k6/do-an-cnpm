package com.example.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import io.jsonwebtoken.JwtException;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    @Test
    void acceptsItsOwnTokenAndRejectsAnotherSigningKey() {
        String firstKey = Base64.getEncoder().encodeToString(new byte[32]);
        byte[] secondBytes = new byte[32];
        secondBytes[0] = 1;
        String secondKey = Base64.getEncoder().encodeToString(secondBytes);
        JwtService issuer = new JwtService(firstKey, 900);
        JwtService other = new JwtService(secondKey, 900);
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "a@example.com", "A", "hash", Role.CUSTOMER);

        String token = issuer.generateAccessToken(user);

        assertEquals(userId, issuer.getUserId(token));
        assertThrows(JwtException.class, () -> other.getUserId(token));
    }
}

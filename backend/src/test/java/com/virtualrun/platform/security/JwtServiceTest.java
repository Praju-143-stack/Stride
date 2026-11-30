package com.virtualrun.platform.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String TEST_SECRET = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    void rejectsWeakJwtSecretUnder32Bytes() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 3600000L));
    }

    @Test
    void generatesAndValidatesTokenAndRejectsTamperedOrExpiredTokens() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 42L);
        user.setEmail("athlete@example.com");
        user.setRole(Role.PARTICIPANT);

        String token = jwtService.generateToken(user);
        assertEquals("athlete@example.com", jwtService.extractEmail(token));
        assertTrue(jwtService.isTokenValid(token, "athlete@example.com"));
        assertFalse(jwtService.isTokenValid(token, "other@example.com"));

        String tampered = token.substring(0, token.length() - 4) + "abcd";
        assertFalse(jwtService.isTokenValid(tampered, "athlete@example.com"));
        assertThrows(JwtException.class, () -> jwtService.extractEmail(tampered));

        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1000L);
        String expired = expiredJwtService.generateToken(user);
        assertFalse(jwtService.isTokenValid(expired, "athlete@example.com"));
    }

    @Test
    void bcryptPasswordEncoderHashesAndVerifiesPasswords() {
        PasswordEncoder encoder = new BCryptPasswordEncoder(12);
        String raw = "RunnerPass123!";
        String hashed = encoder.encode(raw);

        assertNotEquals(raw, hashed);
        assertTrue(hashed.startsWith("$2"));
        assertTrue(encoder.matches(raw, hashed));
        assertFalse(encoder.matches("WrongPass123!", hashed));
    }
}

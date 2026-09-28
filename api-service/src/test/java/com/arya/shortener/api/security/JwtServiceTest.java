package com.arya.shortener.api.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "a-long-random-test-secret-with-more-than-32-bytes";
    @Test void issuesAndParsesIdentityClaims() {
        JwtService jwt = new JwtService(SECRET, 3600);
        var claims = jwt.claims(jwt.issue(42L, "a@example.com"));
        assertEquals("a@example.com", claims.getSubject());
        assertEquals(42, claims.get("uid", Number.class).longValue());
    }
    @Test void rejectsExpiredAndMalformedTokens() {
        JwtService expired = new JwtService(SECRET, -1);
        assertThrows(RuntimeException.class, () -> expired.claims(expired.issue(7L, "a@example.com")));
        assertThrows(RuntimeException.class, () -> new JwtService(SECRET, 3600).claims("not-a-jwt"));
    }
}

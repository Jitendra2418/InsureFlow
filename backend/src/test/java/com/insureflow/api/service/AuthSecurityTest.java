package com.insureflow.api.service;

import com.insureflow.api.support.Http;
import com.insureflow.api.support.Js;
import com.insureflow.api.support.Jwt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Authentication & JWT Security Unit Tests")
class AuthSecurityTest {

    private static final String SECRET = "test-jwt-secret-key-32-bytes-minimum!!";

    @Test
    @DisplayName("Password hashing produces unique salts and verifies correctly")
    void testPasswordHashingAndVerification() {
        String password = "SecurePassword2026!";
        String hash1 = Http.hashPassword(password);
        String hash2 = Http.hashPassword(password);

        assertNotNull(hash1);
        assertNotNull(hash2);
        assertNotEquals(hash1, hash2, "BCrypt should generate unique salts for each hash");

        assertTrue(Http.checkPassword(password, hash1), "Password should verify against hash1");
        assertTrue(Http.checkPassword(password, hash2), "Password should verify against hash2");
        assertFalse(Http.checkPassword("WrongPassword123", hash1), "Wrong password should fail");
    }

    @Test
    @DisplayName("JWT signing and payload claim extraction")
    void testJwtSignAndVerifyClaims() throws Exception {
        Map<String, Object> payload = Js.obj(
                "id", "user-uuid-12345",
                "email", "operator@insureflow.com",
                "role", "OPERATOR",
                "firstName", "Alex",
                "lastName", "Smith"
        );

        String token = Jwt.sign(payload, SECRET);
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3, "JWT must consist of 3 base64url segments");

        Object decoded = Jwt.verify(token, SECRET);
        assertTrue(decoded instanceof Map<?, ?>);
        Map<?, ?> claims = (Map<?, ?>) decoded;

        assertEquals("user-uuid-12345", claims.get("id"));
        assertEquals("operator@insureflow.com", claims.get("email"));
        assertEquals("OPERATOR", claims.get("role"));
        assertEquals("Alex", claims.get("firstName"));
    }

    @Test
    @DisplayName("JWT rejects invalid signatures and tampered tokens")
    void testJwtRejectsTamperedTokens() {
        Map<String, Object> payload = Js.obj("id", "cust-1", "role", "CUSTOMER");
        String token = Jwt.sign(payload, SECRET);

        // Different secret
        assertThrows(Jwt.JwtError.class, () -> Jwt.verify(token, "different-secret-key-1234567890"));

        // Tampered payload segment
        String[] parts = token.split("\\.");
        String tampered = parts[0] + ".eyJpZCI6ImhhY2tlciIsInJvbGUiOiJBRE1JTiJ9." + parts[2];
        assertThrows(Jwt.JwtError.class, () -> Jwt.verify(tampered, SECRET));
    }

    @Test
    @DisplayName("Staff role differentiation logic")
    void testStaffRoleClassification() {
        assertTrue(isStaffRole("ADMIN"));
        assertTrue(isStaffRole("OPERATOR"));
        assertTrue(isStaffRole("OPERATIONS"));
        assertFalse(isStaffRole("CUSTOMER"));
        assertFalse(isStaffRole("GUEST"));
        assertFalse(isStaffRole(null));
    }

    private boolean isStaffRole(String role) {
        if (role == null) return false;
        return "ADMIN".equalsIgnoreCase(role) || "OPERATOR".equalsIgnoreCase(role) || "OPERATIONS".equalsIgnoreCase(role);
    }
}

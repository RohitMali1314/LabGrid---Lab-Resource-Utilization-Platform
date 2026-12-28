package com.project.Lab.Resource.Utilization.Platform;
import com.project.Lab.Resource.Utilization.Platform.security.JwtService;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class JwtServiceTest {
    @Test void jwtRoundTripAndWrongSignatureRejected() {
        JwtService service = new JwtService("unit-test-key-not-a-production-secret-123456");
        String token = service.generateToken(Map.of("role","STUDENT"), "student@example.test");
        assertTrue(service.isTokenValid(token, "student@example.test"));
        assertFalse(service.isTokenValid(token, "someone@example.test"));
        assertThrows(RuntimeException.class, () -> new JwtService("another-unit-test-key-not-production-54321").extractEmail(token));
    }
    @Test void shortKeyRejected() { assertThrows(IllegalStateException.class, () -> new JwtService("short")); }
}

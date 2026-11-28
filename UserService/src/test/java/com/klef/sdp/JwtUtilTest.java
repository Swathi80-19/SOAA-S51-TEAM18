package com.klef.sdp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.klef.sdp.entity.Role;
import com.klef.sdp.security.JwtUtil;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtUtilTest {

    @Test
    void signsCustomerIdentityWithHs256EvenWhenTheConfiguredKeyIsLonger() {
        String secret = "a-test-only-secret-with-at-least-sixty-four-bytes-for-hmac-validation";
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretKey", secret);

        String token = jwtUtil.generateToken("customer@example.test", Role.USER, 42);
        var signed = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token);

        assertEquals("HS256", signed.getHeader().getAlgorithm());
        assertEquals("customer@example.test", signed.getPayload().getSubject());
        assertEquals(42, signed.getPayload().get("userId", Integer.class));
        assertEquals("USER", signed.getPayload().get("role", String.class));
        assertTrue(signed.getPayload().getExpiration().after(new Date()));
        assertTrue(jwtUtil.validateToken(token));
    }
}

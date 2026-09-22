package com.klef.sdp.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.klef.sdp.entity.Role;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {

    private static final String SECRET_KEY =
            "mySecretKeyForSDPProjectAuthentication123456789";

    private SecretKey getSigningKey() {

        return Keys.hmacShaKeyFor(
                SECRET_KEY.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }

    // =========================================================
    // GENERATE TOKEN
    // =========================================================

    public String generateToken(
            String email,
            Role role) {

        return Jwts.builder()

                .subject(email)

                .claim(
                        "role",
                        role.name()
                )

                .issuedAt(new Date())

                .expiration(
                        new Date(
                                System.currentTimeMillis()
                                        + 60 * 60 * 1000
                        )
                )

                .signWith(
                        getSigningKey()
                )

                .compact();
    }

    // =========================================================
    // EXTRACT EMAIL
    // =========================================================

    public String extractEmail(
            String token) {

        Claims claims =
                Jwts.parser()
                        .verifyWith(
                                getSigningKey()
                        )
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

        return claims.getSubject();
    }

    // =========================================================
    // EXTRACT ROLE
    // =========================================================

    public String extractRole(
            String token) {

        Claims claims =
                Jwts.parser()
                        .verifyWith(
                                getSigningKey()
                        )
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

        return claims.get(
                "role",
                String.class
        );
    }

    // =========================================================
    // VALIDATE TOKEN
    // =========================================================

    public boolean validateToken(
            String token) {

        try {

            Claims claims =
                    Jwts.parser()
                            .verifyWith(
                                    getSigningKey()
                            )
                            .build()
                            .parseSignedClaims(token)
                            .getPayload();

            return claims.getSubject() != null &&
                    claims.getExpiration() != null &&
                    claims.getExpiration()
                            .after(new Date());

        } catch (Exception e) {

            return false;
        }
    }
}
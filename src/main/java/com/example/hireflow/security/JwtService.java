package com.example.hireflow.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiration;


    public JwtService(@Value("${jwt.secret}")  String secret, @Value("${jwt.expiration}") long expiration) {
        this.secretKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.expiration = expiration;
    }

    public String generateToken(CustomUserDetails userDetails) {

        Date now = new Date();

        Date expiryDate =
                new Date(now.getTime() + expiration);

        Integer tokenVersion = userDetails.getUser().getTokenVersion();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("userId", userDetails.getUserId())
                .claim(
                        "role",
                        userDetails.getUser()
                                .getRole()
                                .name()
                )
                .claim("tokenVersion", tokenVersion != null ? tokenVersion : 0)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey)
                .compact();
    }

    public String extractUsername(String token) {

        return extractAllClaims(token)
                .getSubject();
    }

    public boolean isTokenValid(
            String token,
            CustomUserDetails userDetails
    ) {
        Claims claims = extractAllClaims(token);
        String username = claims.getSubject();

        if (username == null || !username.equalsIgnoreCase(userDetails.getUsername())) {
            return false;
        }
        if (claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
            return false;
        }
        Integer claimVersion = claims.get("tokenVersion", Integer.class);
        if (claimVersion != null) {
            int currentVersion = userDetails.getUser().getTokenVersion() != null
                    ? userDetails.getUser().getTokenVersion()
                    : 0;
            if (claimVersion != currentVersion) {
                return false;
            }
        }
        return userDetails.isEnabled() && userDetails.isAccountNonLocked();
    }

    private boolean isTokenExpired(String token) {

        return extractAllClaims(token)
                .getExpiration()
                .before(new Date());
    }

    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
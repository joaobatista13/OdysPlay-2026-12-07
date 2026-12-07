package com.aluno.projetoPro01.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;

import com.aluno.projetoPro01.models.enums.ProfileEnum;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JWTUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    @PostConstruct
    void validateConfiguration() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes.");
        }
        if (expiration == null || expiration <= 0) {
            throw new IllegalStateException("jwt.expiration must be greater than zero.");
        }
    }

    public String generateToken(UserDetails userDetails) {
        return generateToken(userDetails.getUsername());
    }

    public String generateToken(UserSpringSecurity userDetails) {
        return generateToken(userDetails.getUsername(), userDetails.getEmail(), userDetails.getActiveProfile(), this.expiration);
    }

    public String generateToken(UserSpringSecurity userDetails, ProfileEnum activeProfile) {
        return generateToken(userDetails.getUsername(), userDetails.getEmail(), activeProfile, this.expiration);
    }

    public String generateToken(String username) {
        return generateToken(username, this.expiration);
    }

    public String generateToken(String username, long customExpirationMillis) {
        return generateToken(username, null, null, customExpirationMillis);
    }

    private String generateToken(String username, String email, ProfileEnum activeProfile, long customExpirationMillis) {
        var tokenBuilder = Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + customExpirationMillis));
        if (email != null && !email.isBlank()) {
            tokenBuilder.claim("email", email);
        }
        if (activeProfile != null) {
            tokenBuilder.claim("activeProfile", activeProfile.name());
        }
        return tokenBuilder.signWith(getSigningKey()).compact();
    }

    public String getUsernameFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims != null ? claims.getSubject() : null;
    }

    public ProfileEnum getActiveProfileFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        if (claims == null) {
            return null;
        }
        String profileClaim = claims.get("activeProfile", String.class);
        if (profileClaim == null || profileClaim.isBlank()) {
            return null;
        }
        try {
            return ProfileEnum.fromNameOrRole(profileClaim);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username != null && username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    public boolean validateToken(String token) {
        Claims claims = getClaimsFromToken(token);
        if (claims != null) {
            String username = claims.getSubject();
            Date expirationDate = claims.getExpiration();
            Date now = new Date(System.currentTimeMillis());
            return username != null && expirationDate != null && now.before(expirationDate);
        }
        return false;
    }

    public boolean isTokenExpired(String token) {
        Claims claims = getClaimsFromToken(token);
        if (claims == null || claims.getExpiration() == null) {
            return true;
        }
        return claims.getExpiration().before(new Date());
    }

    private Claims getClaimsFromToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}

package com.aluno.projetoPro01.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;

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

    /**
     * Gera um token JWT para o usuário autenticado a partir de UserDetails.
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(userDetails.getUsername());
    }

    /**
     * Gera um token JWT com username como subject e email como claim.
     * A senha é usada apenas para autenticação e nunca é incluída no token.
     */
    public String generateToken(UserSpringSecurity userDetails) {
        return generateToken(userDetails.getUsername(), userDetails.getEmail(), this.expiration);
    }

    /**
     * Gera um token JWT com base apenas no username.
     * Subject: username
     * IssuedAt: data atual
     * Expiration: data atual + expiração padrão (24h = 86400000ms)
     * Assinatura: HS256 com a chave secreta
     */
    public String generateToken(String username) {
        return generateToken(username, this.expiration);
    }

    /**
     * Gera um token JWT com tempo de expiração customizado em milissegundos.
     * Útil para testes automatizados de expiração de token.
     */
    public String generateToken(String username, long customExpirationMillis) {
        return generateToken(username, null, customExpirationMillis);
    }

    private String generateToken(String username, String email, long customExpirationMillis) {
        var tokenBuilder = Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + customExpirationMillis));
        if (email != null && !email.isBlank()) {
            tokenBuilder.claim("email", email);
        }
        return tokenBuilder.signWith(getSigningKey()).compact();
    }

    /**
     * Extrai o nome de usuário (subject) do token JWT.
     */
    public String getUsernameFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims != null ? claims.getSubject() : null;
    }

    /**
     * Valida se o token é válido para o usuário fornecido.
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username != null && username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    /**
     * Valida a assinatura e a expiração do token.
     */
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

    /**
     * Verifica se o token já expirou.
     */
    public boolean isTokenExpired(String token) {
        Claims claims = getClaimsFromToken(token);
        if (claims == null || claims.getExpiration() == null) {
            return true;
        }
        return claims.getExpiration().before(new Date());
    }

    /**
     * Extrai as claims (payload) do token JWT.
     * Captura qualquer exceção (token expirado, malformado, etc.) retornando null com segurança.
     */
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

    /**
     * Converte a string secreta em uma chave HMAC compatível com JJWT 0.12+.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}

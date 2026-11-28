package com.ventureseed.contribution.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {
    private final SecretKey key;
    public JwtUtil(@Value("${jwt.secret}") String secret) { this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); }
    public boolean validateToken(String token) { try { return claims(token).getExpiration().after(new Date()); } catch (Exception exception) { return false; } }
    public String email(String token) { return claims(token).getSubject(); }
    public String role(String token) { return claims(token).get("role", String.class); }
    public Long userId(String token) { Object value = claims(token).get("userId"); return value instanceof Number number ? number.longValue() : null; }
    private Claims claims(String token) { return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload(); }
}

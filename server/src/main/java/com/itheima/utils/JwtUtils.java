package com.itheima.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    // 管理端与学生端使用不同签名密钥，隔离一方泄露后可伪造另一方凭证的风险
    @Value("${jwt.secret}")
    private String adminSecret;

    @Value("${jwt.student-secret}")
    private String studentSecret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey adminKey() {
        return Keys.hmacShaKeyFor(adminSecret.getBytes(StandardCharsets.UTF_8));
    }

    private SecretKey studentKey() {
        return Keys.hmacShaKeyFor(studentSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAdminToken(Map<String, Object> claims) {
        return generateToken(claims, adminKey());
    }

    public String generateStudentToken(Map<String, Object> claims) {
        return generateToken(claims, studentKey());
    }

    private String generateToken(Map<String, Object> claims, SecretKey key) {
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    public Claims parseAdminToken(String token) {
        return parseToken(token, adminKey());
    }

    public Claims parseStudentToken(String token) {
        return parseToken(token, studentKey());
    }

    private Claims parseToken(String token, SecretKey key) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAdminTokenExpired(String token) {
        return isTokenExpired(token, adminKey());
    }

    public boolean isStudentTokenExpired(String token) {
        return isTokenExpired(token, studentKey());
    }

    private boolean isTokenExpired(String token, SecretKey key) {
        try {
            parseToken(token, key);
            return false;
        } catch (Exception e) {
            return true;
        }
    }
}

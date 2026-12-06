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

    @Value("${jwt.secret}") // 从 application.yml 中读取 jwt.secret（签名密钥）
    private String secret;

    @Value("${jwt.expiration}") // 从application.yml读取 jwt.expiration（过期时间，单位通常是毫秒，项目设置的是24小时）
    private long expiration;

    // 对secret进行编码，生成 JWT 时使用的密钥
    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    //  生成 Token
    public String generateToken(Map<String, Object> claims) {
        return Jwts.builder()// 创建一个 JWT 构建器
                .claims(claims)// 写入自定义载荷（如 userId、username、角色等）
                .issuedAt(new Date())// 设置签发时间
                .expiration(new Date(System.currentTimeMillis() + expiration))// 设置过期时间（当前时间 + 过期时间）
                .signWith(getKey())// 用密钥签名
                .compact();// 序列化为最终的 JWT 字符串
    }

    // 解析 Token
    public Claims parseToken(String token) {
        return Jwts.parser()// 创建解析器
                .verifyWith(getKey())// 指定验签密钥（与签名密钥一致）
                .build()// 构建解析器对象
                .parseSignedClaims(token)// 解析并校验签名，返回 Jws<Claims>
                .getPayload();// 提取载荷部分（Claims）
    }

    // 判断 Token 是否过期
    public boolean isTokenExpired(String token) {
        try {
            parseToken(token);// 尝试解析（解析过程会自动校验过期时间）
            return false;// 解析成功 => 未过期
        } catch (Exception e) {
            return true;// 解析失败 => 过期
        }
    }
}

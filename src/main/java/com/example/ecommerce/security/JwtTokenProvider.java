package com.example.ecommerce.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 签发与解析工具，算法 HS256。
 *
 * <p>Claims 约定：sub=userId，username，role，iat，exp；不携带密码等敏感信息。</p>
 */
@Component
public class JwtTokenProvider {

    private final String secret;
    private final long expirationMs;
    private final SecretKey secretKey;

    /**
     * 从配置注入签名密钥与有效期。
     *
     * @param secret       签名密钥（至少 32 字节）
     * @param expirationMs 有效期（毫秒）
     */
    public JwtTokenProvider(@Value("${jwt.secret}") String secret,
                            @Value("${jwt.expiration-ms}") long expirationMs) {
        this.secret = secret;
        this.expirationMs = expirationMs;
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发 JWT。
     *
     * @param userId   用户 ID
     * @param username 登录名
     * @param role     角色（USER / ADMIN）
     * @return JWT 字符串
     */
    public String createToken(Long userId, String username, String role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析并校验 JWT，失败时抛出异常。
     *
     * @param token JWT 字符串
     * @return Claims
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 判断 Token 是否有效（未过期且签名正确）。
     *
     * @param token JWT 字符串
     * @return 有效返回 true
     */
    public boolean isValid(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    /**
     * 获取配置的 Token 有效期（毫秒）。
     *
     * @return 有效期毫秒数
     */
    public long getExpirationMs() {
        return expirationMs;
    }

    /**
     * 获取脱敏后的密钥摘要，仅用于日志排查，不输出密钥本身。
     *
     * @return 密钥长度
     */
    public int getSecretLength() {
        return secret == null ? 0 : secret.length();
    }
}

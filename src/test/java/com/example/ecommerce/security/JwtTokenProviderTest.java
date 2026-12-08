package com.example.ecommerce.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JWT 签发/解析/校验测试（架构文档 §7.6）。
 */
@DisplayName("JwtTokenProvider")
class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-with-at-least-32-bytes-length";
    private static final long EXPIRATION_MS = 3_600_000L;

    private final JwtTokenProvider provider = new JwtTokenProvider(SECRET, EXPIRATION_MS);

    @Test
    @DisplayName("签发后解析得到正确的 userId / username / role")
    void createAndParseToken() {
        String token = provider.createToken(10086L, "smoke_user", "ADMIN");
        assertNotNull(token);
        assertEquals(3, token.split("\\.").length, "JWT 应为 header.payload.signature 三段式");

        Claims claims = provider.parseClaims(token);
        assertEquals("10086", claims.getSubject());
        assertEquals("smoke_user", claims.get("username", String.class));
        assertEquals("ADMIN", claims.get("role", String.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
        assertEquals(EXPIRATION_MS, claims.getExpiration().getTime() - claims.getIssuedAt().getTime());
        assertNull(claims.get("password"), "JWT 中禁止携带密码");
    }

    @Test
    @DisplayName("有效 token 校验通过")
    void validTokenIsAccepted() {
        assertTrue(provider.isValid(provider.createToken(1L, "buyer", "USER")));
    }

    @Test
    @DisplayName("过期 token 解析抛 ExpiredJwtException 且 isValid=false")
    void expiredTokenIsRejected() {
        JwtTokenProvider expiredProvider = new JwtTokenProvider(SECRET, -1000L);
        String expiredToken = expiredProvider.createToken(1L, "buyer", "USER");

        assertThrows(ExpiredJwtException.class, () -> expiredProvider.parseClaims(expiredToken));
        assertFalse(expiredProvider.isValid(expiredToken));
    }

    @Test
    @DisplayName("篡改签名的 token 解析抛异常且 isValid=false")
    void tamperedTokenIsRejected() {
        String token = provider.createToken(1L, "buyer", "USER");
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

        assertThrows(JwtException.class, () -> provider.parseClaims(tampered));
        assertFalse(provider.isValid(tampered));
    }

    @Test
    @DisplayName("不同密钥签发的 token 无法通过校验")
    void tokenSignedByOtherKeyIsRejected() {
        JwtTokenProvider another = new JwtTokenProvider(
                "another-secret-key-with-at-least-32-bytes-length!!", EXPIRATION_MS);
        String foreignToken = another.createToken(1L, "buyer", "USER");

        assertFalse(provider.isValid(foreignToken));
        assertThrows(JwtException.class, () -> provider.parseClaims(foreignToken));
    }

    @Test
    @DisplayName("null / 空 / 非 JWT 字符串均判定为无效且不抛异常")
    void blankAndMalformedTokensAreRejected() {
        assertFalse(provider.isValid(null));
        assertFalse(provider.isValid(""));
        assertFalse(provider.isValid("   "));
        assertFalse(provider.isValid("not-a-jwt"));
        assertThrows(JwtException.class, () -> provider.parseClaims("not-a-jwt"));
    }

    @Test
    @DisplayName("有效期与密钥长度可由 getter 读取")
    void configurationGetters() {
        assertEquals(EXPIRATION_MS, provider.getExpirationMs());
        assertEquals(SECRET.length(), provider.getSecretLength());
    }
}

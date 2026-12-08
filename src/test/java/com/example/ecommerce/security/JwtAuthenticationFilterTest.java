package com.example.ecommerce.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * JWT 过滤器行为测试（架构文档 §4.1 / §7.6）：
 * 无 Token 放行、无效 Token 401 终止、有效 Token 写入 SecurityContext。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter 过滤器")
class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-key-with-at-least-32-bytes-length";

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private AuthUserService authUserService;

    @Mock
    private UserDetails userDetails;

    private JwtTokenProvider tokenProvider;
    private JwtAuthenticationFilter filter;
    private StringWriter responseBody;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(SECRET, 3_600_000L);
        filter = new JwtAuthenticationFilter(tokenProvider, authUserService, new ObjectMapper());
        responseBody = new StringWriter();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("无 Authorization 头时放行，不写入认证信息")
    void noTokenPassesThrough() throws Exception {
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn(null);

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("非 Bearer 前缀的 Authorization 头按无 Token 处理")
    void nonBearerHeaderPassesThrough() throws Exception {
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Basic abcdef");

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("无效 Token 直接写回 401 JSON 并终止链路")
    void invalidTokenWrites401AndStopsChain() throws Exception {
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer invalid.token.value");
        when(response.getWriter()).thenReturn(new PrintWriter(responseBody));

        filter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verify(filterChain, never()).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        responseBody.flush();
        assertTrue(responseBody.toString().contains("\"code\":401"), "响应体必须是统一 401 JSON");
    }

    @Test
    @DisplayName("有效 Token 写入 UserPrincipal 与 ROLE_ 权限并继续链路")
    void validTokenPopulatesSecurityContext() throws Exception {
        String token = tokenProvider.createToken(42L, "alice", "ADMIN");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + token);
        when(authUserService.loadUserByUsername("alice")).thenReturn(userDetails);
        when(userDetails.isEnabled()).thenReturn(true);

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal principal = assertInstanceOf(UserPrincipal.class, authentication.getPrincipal());
        assertEquals(42L, principal.getId());
        assertEquals("alice", principal.getUsername());
        assertEquals("ADMIN", principal.getRole());
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("Token 有效但账号被禁用时返回 401 并终止链路")
    void disabledUserIsRejected() throws Exception {
        String token = tokenProvider.createToken(42L, "bob", "USER");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + token);
        when(authUserService.loadUserByUsername("bob")).thenReturn(userDetails);
        when(userDetails.isEnabled()).thenReturn(false);
        when(response.getWriter()).thenReturn(new PrintWriter(responseBody));

        filter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verify(filterChain, never()).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        responseBody.flush();
        assertTrue(responseBody.toString().contains("账号已被禁用"));
    }

    @Test
    @DisplayName("解析阶段任意异常均清理 SecurityContext 并返回 401")
    void unexpectedFailureFailsClosed() throws Exception {
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + tokenProvider.createToken(1L, "x", "USER"));
        when(authUserService.loadUserByUsername(anyString())).thenThrow(new RuntimeException("user service down"));
        when(response.getWriter()).thenReturn(new PrintWriter(responseBody));

        filter.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}

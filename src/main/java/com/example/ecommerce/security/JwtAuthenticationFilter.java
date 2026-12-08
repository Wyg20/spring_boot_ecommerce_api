package com.example.ecommerce.security;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.RoleConstant;
import com.example.ecommerce.config.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT 鉴权过滤器。
 *
 * <ul>
 *   <li>无 Authorization 头：放行，由 SecurityFilterChain 决定是否需要登录；</li>
 *   <li>Token 无效/过期/账号禁用：直接写回 401 JSON 并终止链路；</li>
 *   <li>Token 有效：构造 UserPrincipal 与 ROLE_{role} 权限写入 SecurityContext。</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider tokenProvider;
    private final AuthUserService authUserService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.toLowerCase().startsWith(BEARER_PREFIX.toLowerCase())) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        try {
            if (!tokenProvider.isValid(token)) {
                writeUnauthorized(response, ResultCode.UNAUTHORIZED.getMessage());
                return;
            }
            Claims claims = tokenProvider.parseClaims(token);
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            if (role == null || role.isBlank()) {
                role = RoleConstant.USER;
            }
            UserDetails userDetails = authUserService.loadUserByUsername(username);
            if (!userDetails.isEnabled()) {
                writeUnauthorized(response, "账号已被禁用");
                return;
            }
            UserPrincipal principal = new UserPrincipal(userId, username, role);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority(RoleConstant.ROLE_PREFIX + role)));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception exception) {
            SecurityContextHolder.clearContext();
            writeUnauthorized(response, ResultCode.UNAUTHORIZED.getMessage());
            return;
        }
        filterChain.doFilter(request, response);
    }

    /**
     * 写出 401 统一 JSON 响应。
     *
     * @param response HTTP 响应
     * @param message  错误描述
     * @throws IOException 写出失败
     */
    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        SecurityConfig.writeJson(objectMapper, response, HttpServletResponse.SC_UNAUTHORIZED,
                Result.fail(ResultCode.UNAUTHORIZED, message));
    }
}

package com.example.ecommerce.config;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.security.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Spring Security 配置：无状态 JWT 鉴权、URL 级 RBAC、401/403 统一 JSON 响应。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * BCrypt 密码编码器，strength 固定为 10。
     *
     * @return 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /**
     * 构建安全过滤器链。
     *
     * @param http                   HttpSecurity 构造器
     * @param jwtAuthenticationFilter JWT 解析过滤器
     * @param authenticationEntryPoint 未认证处理器
     * @param accessDeniedHandler    无权限处理器
     * @return 安全过滤器链
     * @throws Exception 配置异常
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            org.springframework.security.web.AuthenticationEntryPoint authenticationEntryPoint,
            org.springframework.security.web.access.AccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/categories",
                                "/api/products",
                                "/api/products/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * 未认证（401）统一 JSON 响应。
     *
     * @param objectMapper JSON 序列化器
     * @return 认证入口处理器
     */
    @Bean
    public org.springframework.security.web.AuthenticationEntryPoint authenticationEntryPoint(ObjectMapper objectMapper) {
        return (request, response, exception) ->
                writeJson(objectMapper, response, HttpServletResponse.SC_UNAUTHORIZED,
                        Result.fail(ResultCode.UNAUTHORIZED));
    }

    /**
     * 无权限（403）统一 JSON 响应。
     *
     * @param objectMapper JSON 序列化器
     * @return 访问拒绝处理器
     */
    @Bean
    public org.springframework.security.web.access.AccessDeniedHandler accessDeniedHandler(ObjectMapper objectMapper) {
        return (request, response, exception) ->
                writeJson(objectMapper, response, HttpServletResponse.SC_FORBIDDEN,
                        Result.fail(ResultCode.FORBIDDEN));
    }

    /**
     * 将统一响应写入 HTTP 响应体。
     *
     * @param objectMapper JSON 序列化器
     * @param response     HTTP 响应
     * @param status       HTTP 状态码
     * @param body         响应体
     * @throws IOException 写出失败
     */
    public static void writeJson(ObjectMapper objectMapper, HttpServletResponse response,
                                 int status, Result<?> body) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}

package com.example.ecommerce.service.impl;

import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.RoleConstant;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserVO;
import com.example.ecommerce.entity.User;
import com.example.ecommerce.mapper.UserMapper;
import com.example.ecommerce.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 认证服务测试（架构文档 §4.1）：用户名唯一、BCrypt 加密、登录签发 JWT。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl 认证")
class AuthServiceImplTest {

    private static final String SECRET = "test-secret-key-with-at-least-32-bytes-length";

    @Mock
    private UserMapper userMapper;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider tokenProvider;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(10);
        tokenProvider = new JwtTokenProvider(SECRET, 86_400_000L);
        authService = new AuthServiceImpl(userMapper, passwordEncoder, tokenProvider);
    }

    @Test
    @DisplayName("注册：用户名重复抛 409 且不插入")
    void registerDuplicateUsernameThrows409() {
        when(userMapper.selectByUsername("alice")).thenReturn(new User());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.register(RegisterRequest.builder()
                        .username("alice").password("secret123").build()));

        assertEquals(ResultCode.CONFLICT, exception.getCode());
        assertEquals("用户名已存在", exception.getMessage());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("注册：密码用 BCrypt 加密存储，绝不落明文，角色 USER")
    void registerStoresBcryptPassword() {
        when(userMapper.selectByUsername("alice")).thenReturn(null);

        UserVO result = authService.register(RegisterRequest.builder()
                .username("alice").password("secret123").build());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User saved = captor.getValue();
        assertNotEquals("secret123", saved.getPassword(), "禁止明文存储密码");
        assertTrue(saved.getPassword().startsWith("$2a$10$"), "应为 BCrypt strength=10 密文");
        assertTrue(passwordEncoder.matches("secret123", saved.getPassword()));
        assertEquals(RoleConstant.USER, saved.getRole());
        assertEquals(1, saved.getStatus());
        assertEquals("alice", saved.getUsername());

        assertEquals("alice", result.getUsername());
        assertEquals(RoleConstant.USER, result.getRole());
        assertFalse(result.toString().contains("password"), "UserVO 不得包含 password 字段");
        assertFalse(result.toString().contains("secret123"));
    }

    @Test
    @DisplayName("登录：密码错误抛 401")
    void loginWrongPasswordThrows401() {
        when(userMapper.selectByUsername("alice")).thenReturn(User.builder()
                .id(1L).username("alice")
                .password(passwordEncoder.encode("correct-pwd"))
                .role(RoleConstant.USER).status(1).build());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login(LoginRequest.builder().username("alice").password("wrong-pwd").build()));

        assertEquals(ResultCode.UNAUTHORIZED, exception.getCode());
    }

    @Test
    @DisplayName("登录：账号被禁用抛 401")
    void loginDisabledUserThrows401() {
        when(userMapper.selectByUsername("alice")).thenReturn(User.builder()
                .id(1L).username("alice")
                .password(passwordEncoder.encode("secret123"))
                .role(RoleConstant.USER).status(0).build());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login(LoginRequest.builder().username("alice").password("secret123").build()));

        assertEquals(ResultCode.UNAUTHORIZED, exception.getCode());
        assertEquals("账号已被禁用", exception.getMessage());
    }

    @Test
    @DisplayName("登录：返回 JWT 与 Bearer 类型，claims 与用户信息一致")
    void loginReturnsJwt() {
        when(userMapper.selectByUsername("alice")).thenReturn(User.builder()
                .id(42L).username("alice")
                .password(passwordEncoder.encode("secret123"))
                .role(RoleConstant.ADMIN).status(1).build());

        LoginResponse response = authService.login(
                LoginRequest.builder().username("alice").password("secret123").build());

        assertEquals("Bearer", response.getTokenType());
        assertEquals(42L, response.getUserId());
        assertEquals("alice", response.getUsername());
        assertEquals(RoleConstant.ADMIN, response.getRole());
        assertEquals(86_400_000L, response.getExpiresIn());
        assertTrue(tokenProvider.isValid(response.getToken()));
        assertEquals("42", tokenProvider.parseClaims(response.getToken()).getSubject());
        assertEquals("ADMIN", tokenProvider.parseClaims(response.getToken()).get("role", String.class));
    }

    @Test
    @DisplayName("getCurrentUser：用户不存在抛 404，存在时不泄露密码")
    void getCurrentUser() {
        when(userMapper.selectById(1L)).thenReturn(null);
        BusinessException exception = assertThrows(BusinessException.class, () -> authService.getCurrentUser(1L));
        assertEquals(ResultCode.NOT_FOUND, exception.getCode());

        when(userMapper.selectById(2L)).thenReturn(User.builder()
                .id(2L).username("bob").password("hashed-secret")
                .role(RoleConstant.USER).status(1).createTime(LocalDateTime.now()).build());
        UserVO vo = authService.getCurrentUser(2L);
        assertEquals("bob", vo.getUsername());
        assertFalse(vo.toString().contains("hashed-secret"));
    }

    @Test
    @DisplayName("getByUsername：空用户名返回 null，不查库")
    void getByUsernameBlankReturnsNull() {
        assertEquals(null, authService.getByUsername(null));
        assertEquals(null, authService.getByUsername("   "));
        verify(userMapper, never()).selectByUsername(any());
    }
}

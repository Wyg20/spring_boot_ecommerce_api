package com.example.ecommerce.controller;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserVO;
import com.example.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册与登录，均公开访问。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户注册与登录")
public class AuthController {

    private final AuthService authService;

    /**
     * 用户注册。
     *
     * @param req 注册请求
     * @return 注册用户信息
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户名 3-50 字符，密码 6-64 字符，密码 BCrypt 加密存储")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(authService.register(req));
    }

    /**
     * 用户登录并签发 JWT。
     *
     * @param req 登录请求
     * @return JWT 登录响应
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "返回 Bearer JWT，后续接口通过 Authorization: Bearer <token> 携带")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }
}

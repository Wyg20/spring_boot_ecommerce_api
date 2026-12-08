package com.example.ecommerce.controller;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.response.UserVO;
import com.example.ecommerce.security.UserPrincipal;
import com.example.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户接口。
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "用户", description = "当前登录用户")
public class UserController {

    private final AuthService authService;

    /**
     * 获取当前登录用户信息。
     *
     * @param principal 当前登录用户
     * @return 用户信息，绝不包含密码
     */
    @GetMapping("/me")
    @Operation(summary = "获取当前用户信息")
    public Result<UserVO> me(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(authService.getCurrentUser(principal.getId()));
    }
}

package com.example.ecommerce.controller;

import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.Result;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserVO;
import com.example.ecommerce.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AuthController 单元测试：Controller 只做委托与 Result 包装，不吞业务异常。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Test
    @DisplayName("register 委托 AuthService 并用 Result.ok 包装")
    void registerDelegatesAndWraps() {
        RegisterRequest request = RegisterRequest.builder().username("alice").password("secret123").build();
        UserVO userVO = UserVO.builder().id(1L).username("alice").role("USER").status(1).build();
        when(authService.register(request)).thenReturn(userVO);

        Result<UserVO> result = new AuthController(authService).register(request);

        assertEquals(200, result.getCode());
        assertEquals(userVO, result.getData());
        verify(authService).register(request);
    }

    @Test
    @DisplayName("register 业务异常向上抛出，不在 Controller 内吞掉")
    void registerPropagatesBusinessException() {
        RegisterRequest request = RegisterRequest.builder().username("alice").password("secret123").build();
        when(authService.register(request))
                .thenThrow(new BusinessException(ResultCode.CONFLICT, "用户名已存在"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> new AuthController(authService).register(request));

        assertEquals(ResultCode.CONFLICT, exception.getCode());
    }

    @Test
    @DisplayName("login 委托 AuthService 并返回 JWT 响应")
    void loginDelegatesAndWraps() {
        LoginRequest request = LoginRequest.builder().username("alice").password("secret123").build();
        LoginResponse loginResponse = LoginResponse.builder()
                .token("jwt-value").tokenType("Bearer").expiresIn(86_400_000L)
                .userId(1L).username("alice").role("USER").build();
        when(authService.login(request)).thenReturn(loginResponse);

        Result<LoginResponse> result = new AuthController(authService).login(request);

        assertEquals(200, result.getCode());
        assertEquals("jwt-value", result.getData().getToken());
        assertEquals("Bearer", result.getData().getTokenType());
        verify(authService).login(request);
    }
}

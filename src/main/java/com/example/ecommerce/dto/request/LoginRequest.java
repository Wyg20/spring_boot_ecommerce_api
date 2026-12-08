package com.example.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户登录请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    /** 登录名。 */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 明文密码。 */
    @NotBlank(message = "密码不能为空")
    private String password;
}

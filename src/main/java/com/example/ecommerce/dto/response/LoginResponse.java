package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录成功响应。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /** JWT 字符串。 */
    private String token;

    /** 固定为 Bearer。 */
    private String tokenType;

    /** 有效期，单位毫秒，与 jwt.expiration-ms 配置一致。 */
    private Long expiresIn;

    /** 用户 ID。 */
    private Long userId;

    /** 登录名。 */
    private String username;

    /** 角色：USER / ADMIN。 */
    private String role;
}

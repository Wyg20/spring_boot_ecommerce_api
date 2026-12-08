package com.example.ecommerce.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 认证成功后写入 SecurityContext 的登录用户载体，供 {@code @AuthenticationPrincipal} 注入。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPrincipal implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 ID。 */
    private Long id;

    /** 登录名。 */
    private String username;

    /** 角色：USER / ADMIN。 */
    private String role;
}

package com.example.ecommerce.common.constant;

/**
 * 角色常量及 Spring Security 权限前缀。
 */
public final class RoleConstant {

    /** 普通用户。 */
    public static final String USER = "USER";

    /** 管理员。 */
    public static final String ADMIN = "ADMIN";

    /** Spring Security 权限前缀，hasRole('ADMIN') 对应 ROLE_ADMIN。 */
    public static final String ROLE_PREFIX = "ROLE_";

    private RoleConstant() {
    }
}

package com.example.ecommerce.service;

import com.example.ecommerce.dto.request.LoginRequest;
import com.example.ecommerce.dto.request.RegisterRequest;
import com.example.ecommerce.dto.response.LoginResponse;
import com.example.ecommerce.dto.response.UserVO;
import com.example.ecommerce.entity.User;

/**
 * 认证与当前用户服务。
 */
public interface AuthService {

    /**
     * 注册新用户（角色固定 USER，不自动登录）。
     *
     * @param req 注册请求
     * @return 用户信息
     */
    UserVO register(RegisterRequest req);

    /**
     * 登录并签发 JWT。
     *
     * @param req 登录请求
     * @return 登录响应
     */
    LoginResponse login(LoginRequest req);

    /**
     * 查询当前登录用户。
     *
     * @param userId 用户 ID
     * @return 用户信息
     */
    UserVO getCurrentUser(Long userId);

    /**
     * 按登录名查询用户，供 Security 加载用户。
     *
     * @param username 登录名
     * @return 用户实体，不存在返回 null
     */
    User getByUsername(String username);
}

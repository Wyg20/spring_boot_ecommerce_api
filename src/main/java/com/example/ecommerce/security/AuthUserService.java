package com.example.ecommerce.security;

import com.example.ecommerce.common.constant.RoleConstant;
import com.example.ecommerce.entity.User;
import com.example.ecommerce.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security 用户加载服务：按用户名查询用户并转换为 UserDetails。
 */
@Service
@RequiredArgsConstructor
public class AuthUserService implements UserDetailsService {

    private final AuthService authService;

    /**
     * 按登录名加载用户信息。
     *
     * @param username 登录名
     * @return Spring Security UserDetails
     * @throws UsernameNotFoundException 用户不存在
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = authService.getByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        String role = user.getRole() == null ? RoleConstant.USER : user.getRole();
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .disabled(user.getStatus() == null || user.getStatus() != 1)
                .authorities(RoleConstant.ROLE_PREFIX + role)
                .build();
    }
}

package com.example.ecommerce.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ecommerce.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户数据访问层。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 按登录名查询用户（唯一索引兜底）。
     *
     * @param username 登录名
     * @return 用户实体，不存在返回 null
     */
    @Select("SELECT id, username, password, role, status, create_time, update_time " +
            "FROM t_user WHERE username = #{username} LIMIT 1")
    User selectByUsername(@Param("username") String username);
}

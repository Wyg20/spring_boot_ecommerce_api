package com.example.ecommerce.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户实体，对应表 t_user。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_user")
public class User {

    /** 用户 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 登录名。 */
    private String username;

    /** BCrypt 密文，禁止序列化到响应。 */
    @JsonIgnore
    private String password;

    /** 角色：USER / ADMIN。 */
    private String role;

    /** 1 启用 / 0 禁用。 */
    private Integer status;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}

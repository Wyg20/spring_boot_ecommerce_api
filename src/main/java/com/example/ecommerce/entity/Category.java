package com.example.ecommerce.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商品分类实体，对应表 t_category。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_category")
public class Category {

    /** 分类 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 分类名称。 */
    private String name;

    /** 父分类 ID，0 为顶级。 */
    private Long parentId;

    /** 排序值，升序。 */
    private Integer sort;

    /** 创建时间。 */
    private LocalDateTime createTime;
}

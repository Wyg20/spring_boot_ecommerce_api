package com.example.ecommerce.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品实体，对应表 t_product。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_product")
public class Product {

    /** 商品 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 商品名称。 */
    private String name;

    /** 商品描述。 */
    private String description;

    /** 售价。 */
    private BigDecimal price;

    /** 库存。 */
    private Integer stock;

    /** 分类 ID。 */
    private Long categoryId;

    /** 1 上架 / 0 下架。 */
    private Integer status;

    /** 图片 URL。 */
    private String image;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}

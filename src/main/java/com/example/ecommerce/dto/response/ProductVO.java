package com.example.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品响应。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductVO {

    /** 商品 ID。 */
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

    /** 分类名称。 */
    private String categoryName;

    /** 1 上架 / 0 下架。 */
    private Integer status;

    /** 图片 URL。 */
    private String image;

    /** 创建时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}

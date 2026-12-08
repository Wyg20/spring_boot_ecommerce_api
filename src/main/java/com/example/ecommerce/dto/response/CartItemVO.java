package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 购物车条目响应，商品信息实时回查 MySQL。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemVO {

    /** 商品 ID。 */
    private Long productId;

    /** 商品名称。 */
    private String productName;

    /** 当前单价。 */
    private BigDecimal price;

    /** 购物车中的数量。 */
    private Integer quantity;

    /** 小计 = 单价 × 数量。 */
    private BigDecimal subtotal;

    /** 图片 URL。 */
    private String image;

    /** 当前库存。 */
    private Integer stock;
}

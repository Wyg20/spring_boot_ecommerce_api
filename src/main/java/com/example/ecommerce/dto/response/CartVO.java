package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * 购物车整体响应。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartVO {

    /** 购物车条目。 */
    private List<CartItemVO> items;

    /** 商品总件数。 */
    private Integer totalQuantity;

    /** 合计金额。 */
    private BigDecimal totalAmount;

    /**
     * 构造空购物车。
     *
     * @return 空购物车响应
     */
    public static CartVO empty() {
        return CartVO.builder()
                .items(Collections.emptyList())
                .totalQuantity(0)
                .totalAmount(BigDecimal.ZERO)
                .build();
    }
}

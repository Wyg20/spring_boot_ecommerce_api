package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 订单明细响应（下单时快照）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemVO {

    /** 商品 ID。 */
    private Long productId;

    /** 下单时商品名称。 */
    private String productName;

    /** 下单时单价。 */
    private BigDecimal price;

    /** 购买数量。 */
    private Integer quantity;
}

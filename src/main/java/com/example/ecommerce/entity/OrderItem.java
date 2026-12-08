package com.example.ecommerce.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 订单明细实体，对应表 t_order_item；商品名称与单价为下单时快照。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_order_item")
public class OrderItem {

    /** 明细 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属订单 ID。 */
    private Long orderId;

    /** 商品 ID。 */
    private Long productId;

    /** 下单时商品名称快照。 */
    private String productName;

    /** 下单时单价快照。 */
    private BigDecimal price;

    /** 购买数量。 */
    private Integer quantity;
}

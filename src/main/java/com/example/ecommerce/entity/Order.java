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
 * 订单实体，对应表 t_order。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_order")
public class Order {

    /** 订单 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 业务订单号。 */
    private String orderNo;

    /** 下单用户 ID。 */
    private Long userId;

    /** 订单总额。 */
    private BigDecimal totalAmount;

    /** 订单状态字符串，见 OrderStatus。 */
    private String status;

    /** 支付时间。 */
    private LocalDateTime payTime;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}

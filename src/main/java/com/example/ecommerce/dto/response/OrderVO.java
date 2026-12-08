package com.example.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单响应，含状态中文描述与明细列表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderVO {

    /** 订单 ID。 */
    private Long id;

    /** 业务订单号。 */
    private String orderNo;

    /** 订单总额。 */
    private BigDecimal totalAmount;

    /** 订单状态值。 */
    private String status;

    /** 订单状态中文描述。 */
    private String statusDesc;

    /** 支付时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime payTime;

    /** 创建时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 订单明细。 */
    private List<OrderItemVO> items;
}

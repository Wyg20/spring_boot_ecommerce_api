package com.example.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 后台更新订单状态请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusRequest {

    /** 目标订单状态字符串，见 OrderStatus。 */
    @NotBlank(message = "订单状态不能为空")
    private String status;
}

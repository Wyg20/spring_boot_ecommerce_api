package com.example.ecommerce.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 加入购物车请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRequest {

    /** 商品 ID。 */
    @NotNull(message = "商品 ID 不能为空")
    private Long productId;

    /** 加入数量。 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量最小为 1")
    @Max(value = 999, message = "数量最大为 999")
    private Integer quantity;
}

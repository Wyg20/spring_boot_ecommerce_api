package com.example.ecommerce.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 后台新增/编辑商品请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSaveRequest {

    /** 商品名称。 */
    @NotBlank(message = "商品名称不能为空")
    private String name;

    /** 商品描述。 */
    private String description;

    /** 售价。 */
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    /** 库存。 */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    /** 分类 ID。 */
    @NotNull(message = "分类 ID 不能为空")
    private Long categoryId;

    /** 图片 URL。 */
    private String image;
}

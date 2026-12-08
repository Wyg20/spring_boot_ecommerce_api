package com.example.ecommerce.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品分类响应。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    /** 分类 ID。 */
    private Long id;

    /** 分类名称。 */
    private String name;

    /** 父分类 ID。 */
    private Long parentId;

    /** 排序值。 */
    private Integer sort;
}

package com.example.ecommerce.common.constant;

/**
 * 商品上下架状态常量。
 */
public final class ProductStatus {

    /** 上架。 */
    public static final Integer ON_SALE = 1;

    /** 下架。 */
    public static final Integer OFF_SALE = 0;

    private ProductStatus() {
    }

    /**
     * 判断商品是否上架。
     *
     * @param status 商品状态
     * @return 上架返回 true，否则 false
     */
    public static boolean isOnSale(Integer status) {
        return ON_SALE.equals(status);
    }
}

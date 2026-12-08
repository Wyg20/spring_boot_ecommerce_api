package com.example.ecommerce.common.constant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品上下架状态常量测试（架构文档 §7.5）。
 */
@DisplayName("ProductStatus 商品状态")
class ProductStatusTest {

    @ParameterizedTest
    @ValueSource(ints = {1})
    @DisplayName("ON_SALE=1 且被识别为上架")
    void onSaleIsOne(Integer status) {
        assertEquals(Integer.valueOf(1), ProductStatus.ON_SALE);
        assertEquals(status, ProductStatus.ON_SALE);
        assertTrue(ProductStatus.isOnSale(status));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2, -1, 99})
    @NullSource
    @DisplayName("非 1（含 null）均不是上架状态")
    void nonOnSaleValuesRejected(Integer status) {
        assertEquals(Integer.valueOf(0), ProductStatus.OFF_SALE);
        assertFalse(ProductStatus.isOnSale(status));
    }
}

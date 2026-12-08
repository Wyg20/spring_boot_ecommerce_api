package com.example.ecommerce.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统一响应结构与异常码表测试（架构文档 §7.2 / §7.3）。
 */
@DisplayName("Result / ResultCode 统一响应")
class ResultTest {

    @ParameterizedTest(name = "{0} -> code={1}, message={2}")
    @CsvSource({
            "SUCCESS, 200, 成功",
            "BAD_REQUEST, 400, 参数错误",
            "UNAUTHORIZED, 401, 未登录或登录已失效",
            "FORBIDDEN, 403, 无权限访问",
            "NOT_FOUND, 404, 资源不存在",
            "CONFLICT, 409, 资源冲突",
            "PRODUCT_OFF_SALE, 4101, 商品已下架",
            "STOCK_NOT_ENOUGH, 4102, 库存不足",
            "CART_EMPTY, 4103, 购物车为空",
            "ORDER_STATUS_INVALID, 4104, 当前订单状态不允许此操作",
            "INTERNAL_ERROR, 500, 服务器内部错误"
    })
    @DisplayName("业务码与默认消息逐项匹配异常码表")
    void resultCodeTableMatchesSpec(String name, int code, String message) {
        ResultCode resultCode = ResultCode.valueOf(name);
        assertEquals(code, resultCode.getCode());
        assertEquals(message, resultCode.getMessage());
    }

    @Test
    @DisplayName("Result.ok(data) 填充 code/message/data/timestamp")
    void okCarriesData() {
        long before = System.currentTimeMillis();
        Result<String> result = Result.ok("payload");
        long after = System.currentTimeMillis();

        assertEquals(200, result.getCode());
        assertEquals("成功", result.getMessage());
        assertEquals("payload", result.getData());
        assertTrue(result.getTimestamp() >= before && result.getTimestamp() <= after,
                "timestamp 必须是毫秒级当前时间");
    }

    @Test
    @DisplayName("Result.ok() 无参版本 data 为 null")
    void okWithoutData() {
        Result<Void> result = Result.ok();
        assertEquals(200, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getTimestamp() > 0);
    }

    @ParameterizedTest
    @CsvSource({
            "PRODUCT_OFF_SALE, 4101",
            "STOCK_NOT_ENOUGH, 4102",
            "CART_EMPTY, 4103",
            "ORDER_STATUS_INVALID, 4104"
    })
    @DisplayName("Result.fail 使用枚举默认消息且 data 为 null")
    void failUsesEnumDefaultMessage(ResultCode code, int expectedCode) {
        Result<Object> result = Result.fail(code);
        assertEquals(expectedCode, result.getCode());
        assertEquals(code.getMessage(), result.getMessage());
        assertNull(result.getData());
        assertTrue(result.getTimestamp() > 0);
    }

    @Test
    @DisplayName("Result.fail 支持自定义消息，null 消息回退默认消息")
    void failSupportsCustomMessage() {
        assertEquals("库存不足，请减少数量", Result.fail(ResultCode.STOCK_NOT_ENOUGH, "库存不足，请减少数量").getMessage());
        assertEquals(ResultCode.CART_EMPTY.getMessage(),
                Result.fail(ResultCode.CART_EMPTY, null).getMessage());
    }

    @Test
    @DisplayName("BusinessException 携带 ResultCode 与消息")
    void businessExceptionCarriesCode() {
        BusinessException exception = new BusinessException(ResultCode.FORBIDDEN, "无权访问该订单");
        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
        assertEquals("无权访问该订单", exception.getMessage());

        BusinessException defaultMessage = new BusinessException(ResultCode.CART_EMPTY);
        assertEquals("购物车为空", defaultMessage.getMessage());
        assertNotNull(defaultMessage.getCode());
    }
}

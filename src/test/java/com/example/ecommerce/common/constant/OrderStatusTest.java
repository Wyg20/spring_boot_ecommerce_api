package com.example.ecommerce.common.constant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单状态机测试：对照架构文档 §7.5 的 5×5 流转矩阵逐格验证。
 */
@DisplayName("OrderStatus 状态机")
class OrderStatusTest {

    /** 合法流转：PENDING_PAY→PAID、PENDING_PAY→CANCELLED、PAID→SHIPPED、SHIPPED→COMPLETED。 */
    @ParameterizedTest(name = "{0} -> {1} 应合法")
    @CsvSource({
            "PENDING_PAY, PAID",
            "PENDING_PAY, CANCELLED",
            "PAID, SHIPPED",
            "SHIPPED, COMPLETED"
    })
    @DisplayName("合法流转返回 true")
    void legalTransitionsReturnTrue(String from, String to) {
        assertTrue(OrderStatus.canTransition(from, to));
        assertTrue(OrderStatus.canTransition(OrderStatus.fromValue(from), OrderStatus.fromValue(to)));
    }

    /** 除 4 条合法流转外，其余 21 格（含自环）全部必须返回 false。 */
    @ParameterizedTest(name = "{0} -> {1} 应非法")
    @CsvSource({
            "PENDING_PAY, PENDING_PAY",
            "PENDING_PAY, SHIPPED",
            "PENDING_PAY, COMPLETED",
            "PAID, PENDING_PAY",
            "PAID, PAID",
            "PAID, COMPLETED",
            "PAID, CANCELLED",
            "SHIPPED, PENDING_PAY",
            "SHIPPED, PAID",
            "SHIPPED, SHIPPED",
            "SHIPPED, CANCELLED",
            "COMPLETED, PENDING_PAY",
            "COMPLETED, PAID",
            "COMPLETED, SHIPPED",
            "COMPLETED, COMPLETED",
            "COMPLETED, CANCELLED",
            "CANCELLED, PENDING_PAY",
            "CANCELLED, PAID",
            "CANCELLED, SHIPPED",
            "CANCELLED, COMPLETED",
            "CANCELLED, CANCELLED"
    })
    @DisplayName("非法流转返回 false")
    void illegalTransitionsReturnFalse(String from, String to) {
        assertFalse(OrderStatus.canTransition(from, to));
        assertFalse(OrderStatus.canTransition(OrderStatus.fromValue(from), OrderStatus.fromValue(to)));
    }

    /** 全组合穷举：断言合法流转集合恰好等于架构文档定义的 4 条，防止实现多开/少开状态。 */
    @Test
    @DisplayName("全 25 种组合穷举校验，合法集合恰好 4 条")
    void exhaustiveMatrixHasExactlyFourLegalEdges() {
        long legalCount = Stream.of(OrderStatus.values())
                .flatMap(from -> Stream.of(OrderStatus.values())
                        .filter(to -> OrderStatus.canTransition(from, to)))
                .count();
        assertEquals(4L, legalCount, "合法流转必须恰好 4 条（架构文档 §7.5）");
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    @DisplayName("任意状态到自身都不可流转")
    void sameStateNeverTransitions(OrderStatus status) {
        assertFalse(OrderStatus.canTransition(status, status));
        assertFalse(OrderStatus.canTransition(status.getValue(), status.getValue()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN", "paid", "PAID "})
    @DisplayName("未知/空状态字符串不抛异常且不可流转")
    void unknownStatesAreRejected(String value) {
        assertFalse(OrderStatus.canTransition(value, OrderStatus.PAID.getValue()));
        assertFalse(OrderStatus.canTransition(OrderStatus.PENDING_PAY.getValue(), value));
    }

    @Test
    @DisplayName("枚举重载对 null 入参安全返回 false")
    void enumOverloadHandlesNull() {
        assertFalse(OrderStatus.canTransition(null, OrderStatus.PAID));
        assertFalse(OrderStatus.canTransition(OrderStatus.PENDING_PAY, null));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING_PAY, 待支付",
            "PAID, 已支付",
            "SHIPPED, 已发货",
            "COMPLETED, 已完成",
            "CANCELLED, 已取消"
    })
    @DisplayName("状态中文描述正确")
    void statusDescIsCorrect(String value, String desc) {
        assertEquals(desc, OrderStatus.getDesc(value));
    }

    @Test
    @DisplayName("fromValue / getDesc 对未知值返回 null / 未知状态")
    void unknownValueMapping() {
        assertNull(OrderStatus.fromValue("NO_SUCH_STATUS"));
        assertNull(OrderStatus.fromValue(null));
        assertEquals("未知状态", OrderStatus.getDesc("NO_SUCH_STATUS"));
    }
}

package com.example.ecommerce.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态枚举与唯一合法流转规则。
 *
 * <p>合法流转：PENDING_PAY → PAID → SHIPPED → COMPLETED；PENDING_PAY → CANCELLED。</p>
 */
@Getter
@AllArgsConstructor
public enum OrderStatus {

    PENDING_PAY("PENDING_PAY", "待支付"),
    PAID("PAID", "已支付"),
    SHIPPED("SHIPPED", "已发货"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    /** 数据库中的状态值。 */
    private final String value;

    /** 中文描述，用于 OrderVO.statusDesc。 */
    private final String desc;

    /**
     * 判断状态流转是否合法，集中定义，禁止散落 if-else。
     *
     * @param from 原状态字符串
     * @param to   目标状态字符串
     * @return 合法返回 true，否则 false
     */
    public static boolean canTransition(String from, String to) {
        OrderStatus fromStatus = fromValue(from);
        OrderStatus toStatus = fromValue(to);
        return canTransition(fromStatus, toStatus);
    }

    /**
     * 枚举维度的状态流转判定。
     *
     * @param from 原状态
     * @param to   目标状态
     * @return 合法返回 true，否则 false
     */
    public static boolean canTransition(OrderStatus from, OrderStatus to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        return switch (from) {
            case PENDING_PAY -> to == PAID || to == CANCELLED;
            case PAID -> to == SHIPPED;
            case SHIPPED -> to == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    /**
     * 按数据库状态值解析枚举。
     *
     * @param value 状态字符串
     * @return 匹配的枚举，未匹配返回 null
     */
    public static OrderStatus fromValue(String value) {
        if (value == null) {
            return null;
        }
        for (OrderStatus status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 获取状态中文描述。
     *
     * @param value 状态字符串
     * @return 中文描述，未知状态返回“未知状态”
     */
    public static String getDesc(String value) {
        OrderStatus status = fromValue(value);
        return status == null ? "未知状态" : status.desc;
    }
}

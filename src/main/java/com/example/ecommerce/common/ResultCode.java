package com.example.ecommerce.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一业务状态码与默认消息。
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已失效"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源冲突"),
    PRODUCT_OFF_SALE(4101, "商品已下架"),
    STOCK_NOT_ENOUGH(4102, "库存不足"),
    CART_EMPTY(4103, "购物车为空"),
    ORDER_STATUS_INVALID(4104, "当前订单状态不允许此操作"),
    INTERNAL_ERROR(500, "服务器内部错误");

    /** 状态码数值。 */
    private final int code;

    /** 默认描述。 */
    private final String message;
}

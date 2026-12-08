package com.example.ecommerce.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应结构：{@code {code, message, data, timestamp}}。
 *
 * @param <T> 业务数据类型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    /** 业务状态码，见 {@link ResultCode}。 */
    private int code;

    /** 响应描述。 */
    private String message;

    /** 业务数据，失败时通常为 null。 */
    private T data;

    /** 毫秒时间戳。 */
    private long timestamp;

    /**
     * 构造无数据的成功响应。
     *
     * @param <T> 业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 构造带数据的成功响应。
     *
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> ok(T data) {
        return Result.<T>builder()
                .code(ResultCode.SUCCESS.getCode())
                .message(ResultCode.SUCCESS.getMessage())
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    /**
     * 构造失败响应，使用枚举默认消息。
     *
     * @param resultCode 错误码枚举
     * @param <T>        业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> fail(ResultCode resultCode) {
        return fail(resultCode, resultCode.getMessage());
    }

    /**
     * 构造失败响应，使用自定义消息。
     *
     * @param resultCode 错误码枚举
     * @param message    自定义错误消息
     * @param <T>        业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        return Result.<T>builder()
                .code(resultCode.getCode())
                .message(message == null ? resultCode.getMessage() : message)
                .data(null)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}

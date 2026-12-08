package com.example.ecommerce.common;

import lombok.Getter;

/**
 * 业务异常：携带 {@link ResultCode}，由全局异常处理器统一包装响应。
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
 
    /** 业务错误码。 */
    private final ResultCode code;

    /**
     * 使用默认消息构造业务异常。
     *
     * @param code 业务错误码
     */
    public BusinessException(ResultCode code) {
        this(code, code.getMessage());
    }

    /**
     * 使用自定义消息构造业务异常。
     *
     * @param code    业务错误码
     * @param message 自定义消息
     */
    public BusinessException(ResultCode code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 使用自定义消息与原因构造业务异常。
     *
     * @param code    业务错误码
     * @param message 自定义消息
     * @param cause   原始异常
     */
    public BusinessException(ResultCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }
}

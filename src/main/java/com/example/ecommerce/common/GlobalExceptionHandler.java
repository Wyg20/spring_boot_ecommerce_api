package com.example.ecommerce.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器：所有异常统一包装为 {@link Result}，Controller 内不捕获业务异常。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常。
     *
     * @param exception 业务异常
     * @return 统一响应与对应 HTTP 状态
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException exception) {
        ResultCode code = exception.getCode();
        log.warn("业务异常：code={}, message={}", code.getCode(), exception.getMessage());
        return ResponseEntity.status(httpStatusOf(code))
                .body(Result.fail(code, exception.getMessage()));
    }

    /**
     * 处理 @Valid 请求体校验失败。
     *
     * @param exception 参数校验异常
     * @return 400 统一响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("；"));
        return badRequest(message.isEmpty() ? ResultCode.BAD_REQUEST.getMessage() : message);
    }

    /**
     * 处理 @Validated 方法参数校验失败。
     *
     * @param exception 约束违反异常
     * @return 400 统一响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("；"));
        return badRequest(message.isEmpty() ? ResultCode.BAD_REQUEST.getMessage() : message);
    }

    /**
     * 处理不可解析的 JSON 请求体。
     *
     * @param exception JSON 解析异常
     * @return 400 统一响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return badRequest("请求体 JSON 格式错误");
    }

    /**
     * 处理缺失的必填请求参数。
     *
     * @param exception 缺失参数异常
     * @return 400 统一响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<Void>> handleMissingParameter(MissingServletRequestParameterException exception) {
        return badRequest("缺少请求参数：" + exception.getParameterName());
    }

    /**
     * 处理请求参数类型转换失败。
     *
     * @param exception 类型转换异常
     * @return 400 统一响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return badRequest("请求参数格式错误：" + exception.getName());
    }

    /**
     * 兜底处理未知异常，日志不打印密码、Token 等敏感内容。
     *
     * @param exception 未知异常
     * @return 500 统一响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleGeneric(Exception exception) {
        log.error("服务器内部错误：{}", exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ResultCode.INTERNAL_ERROR));
    }

    /**
     * 构造 400 响应。
     *
     * @param message 错误描述
     * @return 400 统一响应
     */
    private ResponseEntity<Result<Void>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(ResultCode.BAD_REQUEST, message));
    }

    /**
     * 将字段错误格式化为“字段名: 错误消息”。
     *
     * @param fieldError 字段错误
     * @return 格式化后的错误描述
     */
    private String formatFieldError(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }

    /**
     * 将业务码映射为合适的 HTTP 状态；4xxx 业务码统一映射为 400。
     *
     * @param code 业务错误码
     * @return HTTP 状态
     */
    private HttpStatus httpStatusOf(ResultCode code) {
        return switch (code) {
            case SUCCESS -> HttpStatus.OK;
            case BAD_REQUEST, PRODUCT_OFF_SALE, STOCK_NOT_ENOUGH, CART_EMPTY, ORDER_STATUS_INVALID -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}

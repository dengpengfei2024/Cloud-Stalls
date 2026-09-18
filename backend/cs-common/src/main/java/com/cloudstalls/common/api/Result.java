package com.cloudstalls.common.api;

import com.cloudstalls.common.util.TraceIdUtils;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应体：{ code, message, data, traceId }
 * <p>约定：HTTP 状态码始终为 200，业务结果由 code 表达，便于前端统一拦截。</p>
 */
@Data
public class Result<T> implements Serializable {

    private int code;
    private String message;
    private T data;
    private String traceId;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.setCode(ErrorCode.SUCCESS.getCode());
        result.setMessage(ErrorCode.SUCCESS.getMessage());
        result.setData(data);
        result.setTraceId(TraceIdUtils.currentTraceId());
        return result;
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setTraceId(TraceIdUtils.currentTraceId());
        return result;
    }

    public boolean isSuccess() {
        return code == ErrorCode.SUCCESS.getCode();
    }
}
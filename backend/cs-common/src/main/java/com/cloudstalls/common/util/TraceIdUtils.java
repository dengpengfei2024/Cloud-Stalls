package com.cloudstalls.common.util;

import org.slf4j.MDC;

/**
 * traceId 工具：网关生成后通过 X-Trace-Id 透传，全链路日志统一输出
 */
public final class TraceIdUtils {

    public static final String TRACE_ID = "traceId";

    private TraceIdUtils() {
    }

    public static String currentTraceId() {
        String traceId = MDC.get(TRACE_ID);
        return traceId == null ? "N/A" : traceId;
    }
}
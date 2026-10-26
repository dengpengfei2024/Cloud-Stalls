package com.cloudstalls.trade.sse;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 订单 SSE 推送：用户订阅 orderNo，状态变化时服务端推送。
 * 单实例用内存注册表；多实例可改为 MQ 广播 + 本地推送。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SseEmitterManager {

    private static final long TIMEOUT_MS = 5 * 60 * 1000L;

    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public SseEmitter subscribe(String orderNo) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.computeIfAbsent(orderNo, key -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(orderNo, emitter));
        emitter.onTimeout(() -> remove(orderNo, emitter));
        emitter.onError(e -> remove(orderNo, emitter));
        try {
            emitter.send(SseEmitter.event().name("connected")
                    .data(Map.of("orderNo", orderNo, "message", "已连接")));
        } catch (IOException e) {
            remove(orderNo, emitter);
        }
        return emitter;
    }

    public void publish(String orderNo, Object payload) {
        List<SseEmitter> list = emitters.get(orderNo);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("order-status")
                        .data(objectMapper.writeValueAsString(payload)));
            } catch (Exception e) {
                log.debug("SSE 推送失败，移除连接 orderNo={}", orderNo);
                remove(orderNo, emitter);
                emitter.complete();
            }
        }
    }

    private void remove(String orderNo, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(orderNo);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emitters.remove(orderNo);
            }
        }
    }
}
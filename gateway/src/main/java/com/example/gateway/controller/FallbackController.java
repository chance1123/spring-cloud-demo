package com.example.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 网关层降级：下游服务不可用 / 超时 / 熔断打开时，由 CircuitBreaker 过滤器 forward 到这里。
 */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/order")
    public ResponseEntity<Map<String, Object>> orderFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "code", 503,
                "message", "订单服务暂时不可用，请稍后再试（网关降级）",
                "time", LocalDateTime.now().toString()
        ));
    }
}

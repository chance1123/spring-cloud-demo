package com.example.order.controller;

import com.example.order.model.Order;
import com.example.order.service.OrderService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ObjectProvider<CircuitBreakerRegistry> circuitBreakerRegistry;

    public OrderController(OrderService orderService, ObjectProvider<CircuitBreakerRegistry> circuitBreakerRegistry) {
        this.orderService = orderService;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    /** 远程调用（Feign） */
    @GetMapping("/{id}")
    public Order getOrder(@PathVariable("id") Long id) {
        return orderService.getOrderByFeign(id);
    }

    /** 远程调用（RestTemplate + @LoadBalanced + 编程式熔断） */
    @GetMapping("/{id}/rest")
    public Order getOrderByRest(@PathVariable("id") Long id) {
        return orderService.getOrderByRestTemplate(id);
    }

    /** 超时降级 */
    @GetMapping("/slow/{id}")
    public Order getOrderSlow(@PathVariable("id") Long id) {
        return orderService.getOrderSlow(id);
    }

    /** 异常降级 + 熔断 */
    @GetMapping("/fail/{id}")
    public Order getOrderFail(@PathVariable("id") Long id) {
        return orderService.getOrderFail(id);
    }

    /** 负载均衡 */
    @GetMapping("/lb-test")
    public Map<String, Integer> loadBalanceTest(@RequestParam(value = "times", defaultValue = "10") int times) {
        return orderService.loadBalanceTest(times);
    }

    /** 查看所有熔断器的当前状态和统计数据 */
    @GetMapping("/circuit-breakers")
    public Map<String, Object> circuitBreakers() {
        Map<String, Object> result = new LinkedHashMap<>();
        CircuitBreakerRegistry registry = circuitBreakerRegistry.getIfAvailable();
        if (registry == null) {
            result.put("message", "CircuitBreakerRegistry 不可用");
            return result;
        }
        if (registry.getAllCircuitBreakers().isEmpty()) {
            result.put("message", "还没有熔断器被创建，先调用一次 /orders/1 或 /orders/fail/1");
        }
        for (CircuitBreaker cb : registry.getAllCircuitBreakers()) {
            CircuitBreaker.Metrics m = cb.getMetrics();
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("state", cb.getState().name());
            info.put("failureRate", m.getFailureRate() + "%");
            info.put("bufferedCalls", m.getNumberOfBufferedCalls());
            info.put("failedCalls", m.getNumberOfFailedCalls());
            info.put("notPermittedCalls", m.getNumberOfNotPermittedCalls());
            result.put(cb.getName(), info);
        }
        return result;
    }
}

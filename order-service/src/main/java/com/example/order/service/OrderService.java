package com.example.order.service;

import com.example.order.client.UserClient;
import com.example.order.model.Order;
import com.example.order.model.UserDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final UserClient userClient;
    private final RestTemplate restTemplate;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public OrderService(UserClient userClient,
                        RestTemplate restTemplate,
                        CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.userClient = userClient;
        this.restTemplate = restTemplate;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    /** 方式一：OpenFeign 声明式调用（熔断降级由 Feign 集成自动完成） */
    public Order getOrderByFeign(Long orderId) {
        log.info("查询订单 orderId={}（Feign）", orderId);
        UserDTO user = userClient.getUser(userIdOf(orderId));
        return buildOrder(orderId, user, "feign");
    }

    /** 方式二：@LoadBalanced RestTemplate + 编程式熔断 */
    public Order getOrderByRestTemplate(Long orderId) {
        log.info("查询订单 orderId={}（RestTemplate）", orderId);
        Long userId = userIdOf(orderId);
        UserDTO user = circuitBreakerFactory.create("userServiceRest").run(
                () -> restTemplate.getForObject("http://user-service/users/{id}", UserDTO.class, userId),
                throwable -> {
                    log.warn("RestTemplate 调用降级: {}", throwable.toString());
                    return new UserDTO(userId, "默认用户(降级)", "-", "fallback <- " + throwable.getClass().getSimpleName());
                });
        return buildOrder(orderId, user, "rest-template");
    }

    /** 调用慢接口：Feign readTimeout=3s，下游睡 5s => 超时 => 降级 */
    public Order getOrderSlow(Long orderId) {
        UserDTO user = userClient.getUserSlow(userIdOf(orderId), 5000);
        return buildOrder(orderId, user, "feign-slow");
    }

    /** 调用异常接口：连续调用 5 次以上后熔断器打开，之后直接走降级不再请求下游 */
    public Order getOrderFail(Long orderId) {
        UserDTO user = userClient.getUserFail(userIdOf(orderId));
        return buildOrder(orderId, user, "feign-fail");
    }

    /** 负载均衡演示：连续调用 N 次，统计每个实例被调用的次数 */
    public Map<String, Integer> loadBalanceTest(int times) {
        Map<String, Integer> counter = new LinkedHashMap<>();
        for (int i = 0; i < times; i++) {
            UserDTO user = userClient.getUser(1L);
            counter.merge(user.servedBy(), 1, Integer::sum); // 等价于counter.put(key, counter.getOrDefault(key, 0) + 1);
        }
        return counter;
    }

    private Order buildOrder(Long orderId, UserDTO user, String callType) {
        return new Order(orderId, "商品-" + orderId, new BigDecimal("99.00").add(BigDecimal.valueOf(orderId)),
                user, callType);
    }

    /** 演示数据：订单 n 属于用户 (n % 3) + 1 */
    private Long userIdOf(Long orderId) {
        return (orderId % 3) + 1;
    }
}

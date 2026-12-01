package com.example.order.client;

import com.example.order.model.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 声明式远程调用。
 * - name = 注册中心里的服务名，由 Spring Cloud LoadBalancer 选择具体实例（负载均衡）
 * - fallbackFactory = 调用失败 / 超时 / 熔断打开时的降级逻辑
 *   （需要 spring.cloud.openfeign.circuitbreaker.enabled=true）
 */
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/users/{id}")
    UserDTO getUser(@PathVariable("id") Long id);

    @GetMapping("/users/slow/{id}")
    UserDTO getUserSlow(@PathVariable("id") Long id, @RequestParam("millis") long millis);

    @GetMapping("/users/fail/{id}")
    UserDTO getUserFail(@PathVariable("id") Long id);
}

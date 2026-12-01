package com.example.order.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * 为 user-service 指定独立的负载均衡配置。
 * 默认策略是轮询（RoundRobin）；
 * 在 application.yml 中设置 demo.loadbalancer.strategy=random 可切换为随机策略。
 */
@Configuration
@LoadBalancerClient(name = "user-service", configuration = UserServiceLoadBalancerConfig.class)
public class LoadBalancerConfig {
}

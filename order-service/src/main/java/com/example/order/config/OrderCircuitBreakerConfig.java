package com.example.order.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j 熔断器默认参数（对 Feign 和手动创建的熔断器都生效）。
 *
 * 状态流转：CLOSED --失败率超阈值--> OPEN --等待 10s--> HALF_OPEN --试探成功--> CLOSED
 */
@Configuration
public class OrderCircuitBreakerConfig {

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> defaultCircuitBreakerCustomizer() {
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                        .slidingWindowSize(10)                      // 统计最近 10 次调用
                        .minimumNumberOfCalls(5)                    // 至少 5 次调用才开始计算失败率
                        .failureRateThreshold(50)                   // 失败率 >= 50% 打开熔断
                        .waitDurationInOpenState(Duration.ofSeconds(10)) // 熔断 10s 后进入半开
                        .permittedNumberOfCallsInHalfOpenState(3)   // 半开状态允许 3 次试探
                        .build())
                .timeLimiterConfig(TimeLimiterConfig.custom()
                        .timeoutDuration(Duration.ofSeconds(4))     // 单次调用最长 4s
                        .build())
                .build());
    }
}

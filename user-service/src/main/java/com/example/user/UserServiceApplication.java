package com.example.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 服务提供者。可以用不同端口启动多个实例来演示负载均衡：
 *   java -jar user-service-1.0.0.jar --server.port=8081
 *   java -jar user-service-1.0.0.jar --server.port=8082
 * 引入 eureka-client 依赖后会自动注册到 Eureka，无需 @EnableDiscoveryClient。
 */
@SpringBootApplication
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}

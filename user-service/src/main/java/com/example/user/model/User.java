package com.example.user.model;

/**
 * @param servedBy 处理本次请求的实例端口，用来直观观察负载均衡效果
 */
public record User(Long id, String name, String email, String servedBy) {
}

package com.example.order.model;

import java.math.BigDecimal;

/**
 * @param callType 调用方式：feign / rest-template
 */
public record Order(Long id, String product, BigDecimal amount, UserDTO user, String callType) {
}

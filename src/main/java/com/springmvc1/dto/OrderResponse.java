package com.springmvc1.dto;

import com.springmvc1.model.Order;
import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String customerName,
        String product,
        Integer quantity,
        BigDecimal price,
        BigDecimal total,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerName(),
                order.getProduct(),
                order.getQuantity(),
                order.getPrice(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}

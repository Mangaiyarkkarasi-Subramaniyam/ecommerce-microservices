package com.ecommerce.order_service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.ecommerce.order_service.entity.OrderStatus;

public record OrderResponse (
    Long id,
    String orderNumber,
    OrderStatus status,
    BigDecimal totalAmount,
    Instant createdAt,
    Instant updatedAt,
    String userId,
    List<OrderItemResponse> orderItems
){} 
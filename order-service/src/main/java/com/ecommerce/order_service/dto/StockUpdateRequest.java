package com.ecommerce.order_service.dto;

public record StockUpdateRequest(
    Long productId,
    Integer quantity
){}

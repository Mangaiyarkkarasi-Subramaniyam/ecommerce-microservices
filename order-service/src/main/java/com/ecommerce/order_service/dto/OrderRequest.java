package com.ecommerce.order_service.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record OrderRequest (
    @NotEmpty (message = "orderItems list must not be null/empty")
    List <@Valid @NotNull(message = "orderItem in the order list must not be null") OrderItemRequest> orderItems
){}

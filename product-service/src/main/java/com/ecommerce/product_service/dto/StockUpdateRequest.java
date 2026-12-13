package com.ecommerce.product_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class StockUpdateRequest {
    @NotNull (message = "Product Id is required")
    @Positive (message = "Product Id must be greater than 0")
    private Long productId;

    @NotNull (message = "Quantity is required")
    @Positive (message = "Quantity must be at least 1")
    private Integer quantity;

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getProductId() {
        return this.productId;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getQuantity() {
        return quantity;
    }
}

package com.ecommerce.order_service.client;

import java.math.BigDecimal;

public record ProductDetails (
    Long id,
    String name,
    String sku,
    String productStatus,
    BigDecimal price,
    Integer stockQuantity    
){}

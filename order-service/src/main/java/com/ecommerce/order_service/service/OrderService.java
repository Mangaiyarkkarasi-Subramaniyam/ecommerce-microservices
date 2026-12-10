package com.ecommerce.order_service.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.ecommerce.order_service.client.ProductClient;
import com.ecommerce.order_service.client.ProductDetails;
import com.ecommerce.order_service.dto.OrderItemRequest;
import com.ecommerce.order_service.dto.OrderItemResponse;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.exception.InsufficientStockException;
import com.ecommerce.order_service.exception.ProductUnavailableException;

@Service
public class OrderService {
    private final ProductClient productClient;
    private final OrderPersistenceService orderPersistenceService;

    OrderService(ProductClient productClient, OrderPersistenceService orderPersistenceService) {
        this.productClient = productClient;
        this.orderPersistenceService = orderPersistenceService;
    }

    public OrderResponse getOrderById(Long orderId) {
        Order order = orderPersistenceService.getOrderById(orderId);
        return buildOrderResponse(order);
    }

    public OrderResponse createOrderOrchestration(OrderRequest orderRequest) {
        // 1. Extract unique product IDs to fetch from Product Service
        List<Long> productIds = orderRequest.orderItems()
                .stream()
                .map(OrderItemRequest::productId)
                .distinct()
                .toList();
        Map<Long, ProductDetails> productDetailsMap = productClient.getProductsByIds(productIds);

        // 2. Collect list (productUnavailableIds) of product ids whose product status
        // is not active or the product itself is not available
        List<Long> productUnavailableIds = productIds.stream()
                .filter(id -> !productDetailsMap.containsKey(id))
                .collect(Collectors.toCollection(ArrayList::new));

        productDetailsMap.forEach((productId, productDetails) -> {
            if (!"ACTIVE".equalsIgnoreCase(productDetails.productStatus())) {
                productUnavailableIds.add(productId);
            }
        });

        if (!productUnavailableIds.isEmpty()) {
            throw new ProductUnavailableException("Products unavailable for IDs: " + productUnavailableIds);
        }
        // 3. Validate stock against the total requested quantity per product
        Map<Long, Integer> totalQuantityByProductId = orderRequest.orderItems().stream()
                .collect(Collectors.groupingBy(
                        OrderItemRequest::productId,
                        Collectors.summingInt(OrderItemRequest::quantity)));

        List<String> stockErrors = new ArrayList<>();
        totalQuantityByProductId.forEach((productId, totalQuantity) -> {
            ProductDetails product = productDetailsMap.get(productId);
            if (product.stockQuantity() < totalQuantity) {
                stockErrors.add("Product ID " + productId
                        + " (requested: " + totalQuantity
                        + ", available: " + product.stockQuantity() + ")");
            }
        });

        if (!stockErrors.isEmpty()) {
            throw new InsufficientStockException("Insufficient stock for: " + String.join("; ", stockErrors));
        }

        Order order = orderPersistenceService.createOrder(orderRequest, productDetailsMap);
        return buildOrderResponse(order);
    }

    public OrderResponse cancelOrderById(Long orderId) {
        return buildOrderResponse(orderPersistenceService.cancelOrderById(orderId));
    }

    private OrderResponse buildOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getOrderItems()
                .stream()
                .map(this::buildOrderItemResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                itemResponses);
    }

    private OrderItemResponse buildOrderItemResponse(OrderItem item) {
        BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new OrderItemResponse(
                item.getId(),
                item.getProductId(),
                item.getSku(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                lineTotal);
    }
}

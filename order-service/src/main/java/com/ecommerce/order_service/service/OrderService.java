package com.ecommerce.order_service.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import com.ecommerce.order_service.client.ProductClient;
import com.ecommerce.order_service.client.ProductDetails;
import com.ecommerce.order_service.dto.OrderItemRequest;
import com.ecommerce.order_service.dto.OrderItemResponse;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.dto.StockUpdateRequest;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.exception.InsufficientStockException;
import com.ecommerce.order_service.exception.ProductUnavailableException;

@Service
public class OrderService {
    private final ProductClient productClient;
    private final OrderPersistenceService orderPersistenceService;
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    OrderService(ProductClient productClient, OrderPersistenceService orderPersistenceService) {
        this.productClient = productClient;
        this.orderPersistenceService = orderPersistenceService;
    }

    public OrderResponse getOrderById(Long orderId) {
        Order order = orderPersistenceService.getOrderById(orderId);
        return buildOrderResponse(order);
    }

    public List<OrderResponse> getAllOrders(){
        List<OrderResponse> orderResponseList = new ArrayList<>();
        List<Order> orderList = orderPersistenceService.getAllOrders();
        for (Order order : orderList) {
            orderResponseList.add(buildOrderResponse(order));
        }
        return orderResponseList;
    }

    public OrderResponse createOrderOrchestration(OrderRequest orderRequest, String userId) {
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

        Order order = null;

        try{
            productClient.reduceStockQuantity(buildStockReduceRequestList(orderRequest));
        }
        // HttpClientErrorException.Conflict - Only a 409 from product-service becomes "insufficient stock"
        catch(HttpClientErrorException.Conflict ex){
           throw new InsufficientStockException("Stock changed while placing the order, please try again"); 
        }

        try{
            order = orderPersistenceService.createOrder(orderRequest, productDetailsMap, userId);
        }catch(RuntimeException exOutter){
            try{
                productClient.restoreStockQuantity(buildStockRestoreRequestList(orderRequest));
            }catch(RuntimeException exInner){
                log.error("Failed to restore stock after order save failed and the following are product-quantity details to be restored/increase: "+orderRequest, exInner);
            }
            log.error("Order save failed", exOutter);
           throw exOutter;
        }
        
        return buildOrderResponse(order);
    }

    public OrderResponse cancelOrderById(Long orderId) {
        Order order = orderPersistenceService.cancelOrderById(orderId);
        List<OrderItem> orderItems = order.getOrderItems();
        List<StockUpdateRequest> stockRestoreRequestList = new ArrayList<>();
        for (OrderItem orderItem : orderItems) {
            stockRestoreRequestList.add(new StockUpdateRequest(orderItem.getProductId(), orderItem.getQuantity()));
        }
        try{
            productClient.restoreStockQuantity(stockRestoreRequestList);
        }catch(RuntimeException ex){
            log.error("Failed to restore stock after order cancel succeeded and the following are product-quantity details to be restored/increase: for order " + orderId + ":  stockRestoreRequestList"+stockRestoreRequestList, ex);
        }
        
        return buildOrderResponse(order);
    }

    private List<StockUpdateRequest> buildStockReduceRequestList(OrderRequest orderRequest){
        List<StockUpdateRequest> stockReduceRequestList = new ArrayList<>();
        List<OrderItemRequest> orderItems = orderRequest.orderItems();
        for (OrderItemRequest orderItemRequest : orderItems) {
            StockUpdateRequest stockReduceRequest = new StockUpdateRequest(orderItemRequest.productId(), orderItemRequest.quantity());
            stockReduceRequestList.add(stockReduceRequest);
        }
        return stockReduceRequestList;
    }

        private List<StockUpdateRequest> buildStockRestoreRequestList(OrderRequest orderRequest){
        List<StockUpdateRequest> stockReduceRequestList = new ArrayList<>();
        List<OrderItemRequest> orderItems = orderRequest.orderItems();
        for (OrderItemRequest orderItemRequest : orderItems) {
            StockUpdateRequest stockRestoreRequest = new StockUpdateRequest(orderItemRequest.productId(), orderItemRequest.quantity());
            stockReduceRequestList.add(stockRestoreRequest);
        }
        return stockReduceRequestList;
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
                order.getUserId(),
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

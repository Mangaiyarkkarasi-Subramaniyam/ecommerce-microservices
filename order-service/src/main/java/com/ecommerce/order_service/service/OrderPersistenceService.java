package com.ecommerce.order_service.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.order_service.client.ProductDetails;
import com.ecommerce.order_service.dto.OrderItemRequest;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.exception.OrderNotFoundException;
import com.ecommerce.order_service.exception.OrderNotInPendingException;
import com.ecommerce.order_service.repository.OrderRepository;

@Service
@Transactional(readOnly = true)
public class OrderPersistenceService {
    private final OrderRepository orderRepository;

    OrderPersistenceService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Order getOrderById(Long orderId) {
        return orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order Not Found for the Order Id " + orderId));
    }

    public List<Order> getAllOrders(){
        return orderRepository.findAll();
    }

    @Transactional
    public Order createOrder(OrderRequest orderRequest,
            Map<Long, ProductDetails> productDetailsMap, String userId) {
        Order order = new Order();
        BigDecimal totalAmount = new BigDecimal("0.00");
        order.setStatus(OrderStatus.PENDING);
        order.setUserId(userId);
        for (OrderItemRequest orderItemRequest : orderRequest.orderItems()) {
            if (productDetailsMap.containsKey(orderItemRequest.productId())) {
                ProductDetails productDetails = productDetailsMap.get(orderItemRequest.productId());
                OrderItem orderItem = new OrderItem();
                orderItem.setProductId(productDetails.id());
                orderItem.setProductName(productDetails.name());
                orderItem.setSku(productDetails.sku());
                orderItem.setUnitPrice(productDetails.price());
                orderItem.setQuantity(orderItemRequest.quantity());
                order.addOrderItem(orderItem);
                totalAmount = totalAmount
                        .add(productDetails.price().multiply(BigDecimal.valueOf(orderItemRequest.quantity())));
            }
        }
        order.setTotalAmount(totalAmount);
        return orderRepository.save(order);
    }

    @Transactional
    public Order cancelOrderById(Long orderId) {
        Order order = orderRepository.findByIdWithItems(orderId).orElseThrow(() -> new OrderNotFoundException(
                "Can not cancel the order as the order id is not found, Order ID: " + orderId));
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new OrderNotInPendingException("The Order, order id- " + orderId
                    + " can not be cancelled as order not in pending state.");
        }
        // Dirty checking: Hibernate writes the new status (and @Version, updatedAt) at commit
        order.setStatus(OrderStatus.CANCELLED);
        return order;
    }
}

package com.ecommerce.order_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.order_service.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("select o from Order o left join fetch o.orderItems where o.id= :id")
    Optional<Order> findByIdWithItems(@Param(value = "id") Long id);

    @EntityGraph(attributePaths = "orderItems")
    Optional<Order> findWithItemsByOrderNumber(String orderNumber);
}

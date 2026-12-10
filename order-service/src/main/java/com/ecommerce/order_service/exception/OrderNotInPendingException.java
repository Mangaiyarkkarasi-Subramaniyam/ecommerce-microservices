package com.ecommerce.order_service.exception;

public class OrderNotInPendingException extends RuntimeException{
    public OrderNotInPendingException(String message){
        super(message);
    }
}

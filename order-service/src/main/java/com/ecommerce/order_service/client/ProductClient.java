package com.ecommerce.order_service.client;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;

@Component
public class ProductClient {
    private final RestClient restClient;

    public ProductClient(Builder builder){
        restClient = builder.baseUrl("http://product-service").build();
    }

    public ProductDetails getProductById(Long id){
        return restClient
        .get()
        .uri("/api/products/{id}", id)
        .retrieve()
        .body(ProductDetails.class);
    }

    public Map<Long, ProductDetails> getProductsByIds(List<Long> ids){
        return restClient
        .post()
        .uri("/api/products/batch")
        .contentType(MediaType.APPLICATION_JSON)
        .body(ids)
        .retrieve()
        // Anonymous subclass captures Map<Long, ProductDetails> in bytecode Signature metadata to bypass type erasure.
        .body(new ParameterizedTypeReference<Map<Long, ProductDetails>>(){}); 
    }
}

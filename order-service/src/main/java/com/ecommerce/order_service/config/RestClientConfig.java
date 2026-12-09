package com.ecommerce.order_service.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;

@Configuration 
public class RestClientConfig{
    @Bean 
    @LoadBalanced 
    Builder restClientBuilder(){
        return RestClient.builder();
    }
}
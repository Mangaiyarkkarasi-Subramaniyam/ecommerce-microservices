package com.ecommerce.api_gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain filterChain(ServerHttpSecurity http){
        http
        //turn off csrf
        .csrf(csrf -> csrf.disable())
        //Require a valid token for every request
        //.authorizeExchange(exchange -> exchange.anyExchange().authenticated())

        .authorizeExchange(exchange -> exchange
            .pathMatchers(HttpMethod.GET, "/api/products/**").hasRole("USER")
            .pathMatchers("/api/products/**").hasAnyRole("ADMIN")
            .pathMatchers(HttpMethod.GET, "/api/orders").hasRole("ADMIN")
            .pathMatchers("/api/orders/**").hasAnyRole("USER")
            .anyExchange().authenticated())

        //Read the token as a JWT
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthConverter())));
        return http.build();
    }

    private ReactiveJwtAuthenticationConverterAdapter jwtAuthConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if(realmAccess == null){
            return List.of();
        }
        @SuppressWarnings("unchecked")
        Collection<String> roles = (Collection<String>)realmAccess.get("roles");

        if(roles == null){
            return List.of();
        }

        return roles.stream()
        .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_"+role)).toList();

    });
    return new ReactiveJwtAuthenticationConverterAdapter(converter);
}
}

package com.ecommerce.order_service.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception{
        return http
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(request -> request
            .requestMatchers(HttpMethod.GET, "/api/orders/{id}").hasRole("USER")
            .requestMatchers(HttpMethod.GET, "/api/orders").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/orders/{id}/cancel").hasRole("USER")
            .requestMatchers(HttpMethod.POST, "/api/orders").hasRole("USER")
            .anyRequest().authenticated()
        )
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthConverter())))
        .build();
    }

    private JwtAuthenticationConverter jwtAuthConverter() {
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
    return converter;
}
}

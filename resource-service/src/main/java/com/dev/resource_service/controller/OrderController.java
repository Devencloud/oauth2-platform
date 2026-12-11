package com.dev.resource_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.dev.resource_service.order.OrderResponse;
import com.dev.resource_service.order.OrderService;
import com.dev.resource_service.order.PlaceOrderRequest;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@AuthenticationPrincipal Jwt jwt, @RequestBody PlaceOrderRequest request) {
        return orderService.place(userId(jwt), request);
    }

    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal Jwt jwt) {
        return orderService.listFor(userId(jwt));
    }

    // sub = numeric user id (set by TokenClaimsConfig in the auth server)
    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
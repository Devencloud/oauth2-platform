package com.dev.resource_service.order;

import java.util.List;

public record PlaceOrderRequest(List<Line> items) {
    public record Line(Long menuItemId, Integer quantity) {}
}
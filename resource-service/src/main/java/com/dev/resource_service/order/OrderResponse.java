package com.dev.resource_service.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, BigDecimal total, Instant createdAt, List<Item> items) {

    public record Item(Long menuItemId, String name, BigDecimal unitPrice, int quantity) {}

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getTotal(), o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new Item(i.getMenuItemId(), i.getName(), i.getUnitPrice(), i.getQuantity()))
                        .toList());
    }
}
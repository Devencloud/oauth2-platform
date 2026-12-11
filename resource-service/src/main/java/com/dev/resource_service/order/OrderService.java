package com.dev.resource_service.order;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dev.resource_service.restaurant.CatalogStore;
import com.dev.resource_service.restaurant.MenuItem;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final CatalogStore catalog;

    public OrderService(OrderRepository orders, CatalogStore catalog) {
        this.orders = orders;
        this.catalog = catalog;
    }

        @Transactional
    public OrderResponse place(Long userId, PlaceOrderRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw bad("Order must contain at least one item");
        }

        Order order = new Order(userId);
        Set<Long> seen = new HashSet<>();
        Long restaurantId = null;   // all items must belong to this restaurant

        for (PlaceOrderRequest.Line line : request.items()) {
            if (line.menuItemId() == null || line.quantity() == null || line.quantity() < 1) {
                throw bad("Each item needs a menuItemId and a quantity of at least 1");
            }
            if (!seen.add(line.menuItemId())) {
                throw bad("Duplicate menuItemId: " + line.menuItemId());
            }
            // real name and price come from the server, never from the browser
            MenuItem menuItem = catalog.findMenuItem(line.menuItemId())
                    .orElseThrow(() -> bad("Unknown menuItemId: " + line.menuItemId()));

            // first item decides the restaurant; every other item must match it
            if (restaurantId == null) {
                restaurantId = menuItem.restaurantId();
            } else if (!restaurantId.equals(menuItem.restaurantId())) {
                throw bad("All items in an order must be from the same restaurant");
            }

            order.addItem(new OrderItem(menuItem.id(), menuItem.name(), menuItem.price(), line.quantity()));
        }

        return OrderResponse.from(orders.save(order));
    }

    
    @Transactional(readOnly = true)
    public List<OrderResponse> listFor(Long userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
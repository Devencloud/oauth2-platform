
package com.dev.resource_service.restaurant;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

// Hardcoded restaurants and menus, kept in memory
@Component
public class CatalogStore {

    private final List<Restaurant> restaurants = List.of(
            new Restaurant(1L, "Domino's", "Pizza"),
            new Restaurant(2L, "McDonald's", "Burgers"),
            new Restaurant(3L, "KFC", "Fried Chicken"),
            new Restaurant(4L, "Pizza Hut", "Pizza"),
            new Restaurant(5L, "Ghar Ka Khana", "Home-style Meals"),
            new Restaurant(6L, "Subway", "Sandwiches")
    );

    private final List<MenuItem> menuItems = List.of(
            new MenuItem(101L, 1L, "Margherita Pizza", new BigDecimal("249")),
            new MenuItem(102L, 1L, "Farmhouse Pizza", new BigDecimal("459")),
            new MenuItem(103L, 1L, "Garlic Breadsticks", new BigDecimal("129")),

            new MenuItem(201L, 2L, "McAloo Tikki Burger", new BigDecimal("69")),
            new MenuItem(202L, 2L, "McChicken Burger", new BigDecimal("159")),
            new MenuItem(203L, 2L, "Medium Fries", new BigDecimal("119")),

            new MenuItem(301L, 3L, "Zinger Burger", new BigDecimal("199")),
            new MenuItem(302L, 3L, "Hot Wings (4 pc)", new BigDecimal("229")),
            new MenuItem(303L, 3L, "Popcorn Chicken", new BigDecimal("179")),

            new MenuItem(401L, 4L, "Veggie Supreme Pizza", new BigDecimal("479")),
            new MenuItem(402L, 4L, "Chicken Tikka Pizza", new BigDecimal("529")),
            new MenuItem(403L, 4L, "Garlic Bread", new BigDecimal("149")),

            new MenuItem(501L, 5L, "Dal Rice Thali", new BigDecimal("149")),
            new MenuItem(502L, 5L, "Rajma Chawal", new BigDecimal("159")),
            new MenuItem(503L, 5L, "Aloo Paratha with Curd", new BigDecimal("99")),

            // Subway
            new MenuItem(601L, 6L, "Veggie Delight Sub", new BigDecimal("179")),
            new MenuItem(602L, 6L, "Paneer Tikka Sub", new BigDecimal("219")),
            new MenuItem(603L, 6L, "Chicken Tikka Sub", new BigDecimal("249"))
    );

    public List<Restaurant> findAllRestaurants() {
        return restaurants;
    }

    public Optional<Restaurant> findRestaurant(Long id) {
        return restaurants.stream()
                .filter(r -> r.id().equals(id))
                .findFirst();
    }

    public List<MenuItem> menuOf(Long restaurantId) {
        return menuItems.stream()
                .filter(m -> m.restaurantId().equals(restaurantId))
                .toList();
    }

    public Optional<MenuItem> findMenuItem(Long id) {
        return menuItems.stream()
                .filter(m -> m.id().equals(id))
                .findFirst();
    }
}

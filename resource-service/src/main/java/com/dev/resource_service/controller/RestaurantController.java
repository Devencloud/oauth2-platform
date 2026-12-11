package com.dev.resource_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.dev.resource_service.restaurant.CatalogStore;
import com.dev.resource_service.restaurant.MenuItem;
import com.dev.resource_service.restaurant.Restaurant;





@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final CatalogStore catalog;

    public RestaurantController(CatalogStore catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<Restaurant> all() {
        return catalog.findAllRestaurants();
    }

    @GetMapping("/{id}/menu")
    public List<MenuItem> menu(@PathVariable Long id) {
        catalog.findRestaurant(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        return catalog.menuOf(id);
    }
}
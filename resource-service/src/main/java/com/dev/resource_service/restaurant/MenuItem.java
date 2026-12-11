package com.dev.resource_service.restaurant;

import java.math.BigDecimal;

public record MenuItem(Long id, Long restaurantId, String name, BigDecimal price) {}
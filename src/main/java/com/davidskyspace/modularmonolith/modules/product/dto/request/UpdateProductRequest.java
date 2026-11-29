package com.davidskyspace.modularmonolith.modules.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record UpdateProductRequest(
        @NotBlank(message = "name is required") String name,
        String description,
        @NotNull(message = "price is required") @Positive(message = "price must be positive") BigDecimal price,
        @NotNull(message = "stock is required") @PositiveOrZero(message = "stock cannot be negative") Integer stock) {
}

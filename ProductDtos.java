package com.liveshop.dto;

import com.liveshop.entity.Product;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class ProductDtos {
    private ProductDtos() {}

    public record ProductRequest(
            @NotBlank String name,
            String description,
            String imageUrls,                       // comma-separated
            @NotNull @DecimalMin("0.0") BigDecimal price,
            @NotNull @Min(0) Integer stock,
            Boolean active
    ) {}

    public record ProductResponse(
            Long id,
            String name,
            String description,
            String imageUrls,
            String primaryImage,
            BigDecimal price,
            int stock,
            boolean active
    ) {
        public static ProductResponse from(Product p) {
            String primary = null;
            if (p.getImageUrls() != null && !p.getImageUrls().isBlank()) {
                primary = p.getImageUrls().split(",")[0].trim();
            }
            return new ProductResponse(
                    p.getId(), p.getName(), p.getDescription(), p.getImageUrls(),
                    primary, p.getPrice(), p.getStock(), p.isActive());
        }
    }
}

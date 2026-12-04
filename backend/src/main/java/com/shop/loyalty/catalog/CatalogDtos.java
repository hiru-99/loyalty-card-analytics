package com.shop.loyalty.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record NamedRef(Long id, String name) {
        public static NamedRef of(Brand b) {
            return new NamedRef(b.getId(), b.getName());
        }

        public static NamedRef of(Category c) {
            return new NamedRef(c.getId(), c.getName());
        }
    }

    public record NameRequest(@NotBlank String name) {
    }

    public record ProductResponse(Long id, String sku, String name, BigDecimal price, boolean active,
                                  NamedRef brand, NamedRef category) {
        public static ProductResponse of(Product p) {
            return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getPrice(), p.isActive(),
                    NamedRef.of(p.getBrand()), NamedRef.of(p.getCategory()));
        }
    }

    public record ProductRequest(@NotBlank String sku,
                                 @NotBlank String name,
                                 @NotNull Long brandId,
                                 @NotNull Long categoryId,
                                 @NotNull @DecimalMin("0.01") BigDecimal price) {
    }
}

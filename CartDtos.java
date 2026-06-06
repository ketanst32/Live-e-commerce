package com.liveshop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {
    private CartDtos() {}

    public record AddToCartRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity,
            Long sourceStreamId          // optional: stream the item was bought from
    ) {}

    public record CartLine(
            Long productId,
            String name,
            String primaryImage,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {}

    public record CartResponse(
            List<CartLine> items,
            BigDecimal total
    ) {}
}

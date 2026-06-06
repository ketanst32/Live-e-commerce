package com.liveshop.dto;

import com.liveshop.entity.Order;
import com.liveshop.entity.OrderStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    /** Checkout the current server-side cart. Optionally attribute to a stream. */
    public record CheckoutRequest(
            Long streamId
    ) {}

    /** Buy a single product directly (the in-stream "Buy now" button). */
    public record BuyNowRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity,
            Long streamId
    ) {}

    public record OrderLine(
            Long productId,
            String name,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record OrderResponse(
            Long id,
            OrderStatus status,
            BigDecimal total,
            Instant createdAt,
            Long streamId,
            List<OrderLine> items
    ) {
        public static OrderResponse from(Order o) {
            List<OrderLine> lines = o.getItems().stream()
                    .map(i -> new OrderLine(
                            i.getProduct().getId(),
                            i.getProduct().getName(),
                            i.getQuantity(),
                            i.getUnitPrice(),
                            i.getLineTotal()))
                    .toList();
            return new OrderResponse(
                    o.getId(), o.getStatus(), o.getTotal(), o.getCreatedAt(),
                    o.getStream() != null ? o.getStream().getId() : null, lines);
        }
    }
}

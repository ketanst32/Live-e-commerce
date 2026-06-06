package com.liveshop.controller;

import com.liveshop.dto.OrderDtos.*;
import com.liveshop.security.SecurityUtils;
import com.liveshop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Authenticated buyer orders: checkout, buy-now, history. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    private Long uid() {
        return SecurityUtils.currentUserId();
    }

    @GetMapping
    public List<OrderResponse> myOrders() {
        return orderService.listForUser(uid());
    }

    /** Checkout the current cart. Optionally attribute the sale to a stream. */
    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@RequestBody(required = false) CheckoutRequest req) {
        Long streamId = req != null ? req.streamId() : null;
        return orderService.checkout(uid(), streamId);
    }

    /** Buy a single product immediately (in-stream "Buy now"). */
    @PostMapping("/buy-now")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse buyNow(@Valid @RequestBody BuyNowRequest req) {
        return orderService.buyNow(uid(), req);
    }
}

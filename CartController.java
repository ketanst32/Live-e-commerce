package com.liveshop.controller;

import com.liveshop.dto.CartDtos.AddToCartRequest;
import com.liveshop.dto.CartDtos.CartResponse;
import com.liveshop.security.SecurityUtils;
import com.liveshop.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Authenticated buyer cart. */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    private Long uid() {
        return SecurityUtils.currentUserId();
    }

    @GetMapping
    public CartResponse cart() {
        return cartService.getCart(uid());
    }

    @PostMapping("/items")
    public CartResponse add(@Valid @RequestBody AddToCartRequest req) {
        return cartService.add(uid(), req);
    }

    @PutMapping("/items/{productId}")
    public CartResponse update(@PathVariable Long productId, @RequestBody Map<String, Integer> body) {
        int qty = body.getOrDefault("quantity", 1);
        return cartService.updateQuantity(uid(), productId, qty);
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse remove(@PathVariable Long productId) {
        return cartService.remove(uid(), productId);
    }

    @DeleteMapping
    public CartResponse clear() {
        cartService.clear(uid());
        return cartService.getCart(uid());
    }
}

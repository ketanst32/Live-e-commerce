package com.liveshop.service;

import com.liveshop.common.ApiExceptions.BadRequestException;
import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.dto.CartDtos.*;
import com.liveshop.entity.CartItem;
import com.liveshop.entity.Product;
import com.liveshop.entity.User;
import com.liveshop.repository.CartItemRepository;
import com.liveshop.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Server-side cart, keyed by user. */
@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductService productService;

    public CartService(CartItemRepository cartItemRepository,
                       UserRepository userRepository,
                       ProductService productService) {
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productService = productService;
    }

    public CartResponse getCart(Long userId) {
        return toResponse(cartItemRepository.findByUserId(userId));
    }

    @Transactional
    public CartResponse add(Long userId, AddToCartRequest req) {
        Product product = productService.getEntity(req.productId());
        if (!product.isActive()) {
            throw new BadRequestException("Product is not available");
        }
        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, req.productId())
                .orElseGet(() -> {
                    CartItem ci = new CartItem();
                    ci.setUser(userRef(userId));
                    ci.setProduct(product);
                    ci.setQuantity(0);
                    return ci;
                });
        item.setQuantity(item.getQuantity() + req.quantity());
        item.setSourceStreamId(req.sourceStreamId());
        if (item.getQuantity() > product.getStock()) {
            throw new BadRequestException("Not enough stock for " + product.getName());
        }
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse updateQuantity(Long userId, Long productId, int quantity) {
        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new NotFoundException("Item not in cart"));
        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            if (quantity > item.getProduct().getStock()) {
                throw new BadRequestException("Not enough stock");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        return getCart(userId);
    }

    @Transactional
    public CartResponse remove(Long userId, Long productId) {
        cartItemRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(cartItemRepository::delete);
        return getCart(userId);
    }

    @Transactional
    public void clear(Long userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    private CartResponse toResponse(List<CartItem> items) {
        List<CartLine> lines = items.stream().map(i -> {
            Product p = i.getProduct();
            String img = (p.getImageUrls() != null && !p.getImageUrls().isBlank())
                    ? p.getImageUrls().split(",")[0].trim() : null;
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            return new CartLine(p.getId(), p.getName(), img, p.getPrice(), i.getQuantity(), lineTotal);
        }).toList();
        BigDecimal total = lines.stream().map(CartLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(lines, total);
    }

    private User userRef(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}

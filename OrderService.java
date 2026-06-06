package com.liveshop.service;

import com.liveshop.common.ApiExceptions.BadRequestException;
import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.dto.OrderDtos.*;
import com.liveshop.dto.StreamEvent;
import com.liveshop.entity.*;
import com.liveshop.realtime.StreamEventPublisher;
import com.liveshop.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Checkout and direct ("Buy now") purchases.
 *
 * Checkout is mocked (no payment gateway): stock is decremented, the order is
 * marked PAID, the cart is cleared, and — when the purchase is attributed to a
 * stream — a PURCHASE activity event is broadcast to that stream's watchers.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductService productService;
    private final StreamRepository streamRepository;
    private final StreamEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        CartItemRepository cartItemRepository,
                        UserRepository userRepository,
                        ProductService productService,
                        StreamRepository streamRepository,
                        StreamEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productService = productService;
        this.streamRepository = streamRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<OrderResponse> listForUser(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(OrderResponse::from).toList();
    }

    /** Checkout the user's whole cart. */
    @Transactional
    public OrderResponse checkout(Long userId, Long streamId) {
        List<CartItem> cart = cartItemRepository.findByUserId(userId);
        if (cart.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }
        Order order = newOrder(userId, streamId);
        for (CartItem ci : cart) {
            addLine(order, ci.getProduct(), ci.getQuantity());
        }
        finalize(order);
        cartItemRepository.deleteByUserId(userId);

        broadcastPurchase(order, userId);
        return OrderResponse.from(order);
    }

    /** Buy a single product immediately (the in-stream "Buy now" button). */
    @Transactional
    public OrderResponse buyNow(Long userId, BuyNowRequest req) {
        Product product = productService.getEntity(req.productId());
        Order order = newOrder(userId, req.streamId());
        addLine(order, product, req.quantity());
        finalize(order);

        broadcastPurchase(order, userId);
        return OrderResponse.from(order);
    }

    // ---- helpers ----

    private Order newOrder(Long userId, Long streamId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Order order = new Order();
        order.setUser(user);
        if (streamId != null) {
            Stream stream = streamRepository.findById(streamId)
                    .orElseThrow(() -> new NotFoundException("Stream " + streamId + " not found"));
            order.setStream(stream);
        }
        return order;
    }

    private void addLine(Order order, Product product, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be positive");
        }
        if (!product.isActive()) {
            throw new BadRequestException(product.getName() + " is not available");
        }
        if (product.getStock() < quantity) {
            throw new BadRequestException("Not enough stock for " + product.getName());
        }
        product.setStock(product.getStock() - quantity);
        order.addItem(new OrderItem(product, quantity, product.getPrice()));
    }

    private void finalize(Order order) {
        BigDecimal total = order.getItems().stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotal(total);
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
    }

    private void broadcastPurchase(Order order, Long userId) {
        if (order.getStream() == null) return;
        String buyer = userRepository.findById(userId).map(User::getFullName).orElse("Someone");
        String first = order.getItems().isEmpty() ? "a product"
                : order.getItems().get(0).getProduct().getName();
        int extra = order.getItems().size() - 1;
        String label = extra > 0 ? first + " (+" + extra + " more)" : first;
        eventPublisher.publish(order.getStream().getId(),
                StreamEvent.purchase(order.getStream().getId(), buyer + " just bought " + label + "!"));
    }
}

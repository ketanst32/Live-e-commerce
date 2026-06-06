package com.liveshop.entity;

/** Order lifecycle. Checkout is mocked, so orders land as PAID immediately. */
public enum OrderStatus {
    PENDING,
    PAID,
    CANCELLED
}

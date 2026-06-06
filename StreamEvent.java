package com.liveshop.dto;

import java.time.Instant;

/**
 * A real-time event broadcast over STOMP to /topic/streams/{id}.
 * Carries viewer-count changes, featured-product updates, go-live / ended
 * transitions, and lightweight in-stream activity (purchases, chat-style pings).
 */
public record StreamEvent(
        Type type,
        Long streamId,
        Integer viewerCount,        // for VIEWER_COUNT / VIEWER_JOIN / VIEWER_LEAVE
        Long featuredProductId,     // for FEATURED_PRODUCT
        String message,             // human-readable note (e.g. "Someone just bought X!")
        Instant timestamp
) {
    public enum Type {
        VIEWER_COUNT,
        FEATURED_PRODUCT,
        STREAM_LIVE,
        STREAM_ENDED,
        PURCHASE,
        ACTIVITY
    }

    public static StreamEvent viewerCount(Long streamId, int count) {
        return new StreamEvent(Type.VIEWER_COUNT, streamId, count, null, null, Instant.now());
    }

    public static StreamEvent featured(Long streamId, Long productId) {
        return new StreamEvent(Type.FEATURED_PRODUCT, streamId, null, productId, null, Instant.now());
    }

    public static StreamEvent live(Long streamId) {
        return new StreamEvent(Type.STREAM_LIVE, streamId, null, null, "Stream is now live", Instant.now());
    }

    public static StreamEvent ended(Long streamId) {
        return new StreamEvent(Type.STREAM_ENDED, streamId, null, null, "Stream has ended", Instant.now());
    }

    public static StreamEvent purchase(Long streamId, String message) {
        return new StreamEvent(Type.PURCHASE, streamId, null, null, message, Instant.now());
    }
}

package com.liveshop.dto;

import com.liveshop.entity.Stream;
import com.liveshop.entity.StreamProduct;
import com.liveshop.entity.StreamStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class StreamDtos {
    private StreamDtos() {}

    /** Admin schedules a stream: pick the streamer, date/time, and assigned products (4+). */
    public record CreateStreamRequest(
            @NotBlank String title,
            String description,
            @NotNull Long streamerId,
            @NotNull Instant scheduledStartTime,
            @NotNull List<Long> productIds      // order preserved as display order
    ) {}

    /** Replace the set of products assigned to a stream. */
    public record AssignProductsRequest(
            @NotNull List<Long> productIds
    ) {}

    /** Lightweight card for browse listings. */
    public record StreamSummary(
            Long id,
            String title,
            StreamStatus status,
            String streamerDisplayName,
            Instant scheduledStartTime,
            Instant actualStartTime,
            Instant endedAt,
            int productCount,
            int viewerCount
    ) {}

    /** Full detail for the watch page. */
    public record StreamDetail(
            Long id,
            String title,
            String description,
            StreamStatus status,
            Long streamerId,
            String streamerDisplayName,
            Instant scheduledStartTime,
            Instant actualStartTime,
            Instant endedAt,
            String playbackUrl,
            Long featuredProductId,
            int viewerCount,
            List<ProductDtos.ProductResponse> products
    ) {
        public static StreamDetail from(Stream s, int viewerCount) {
            List<ProductDtos.ProductResponse> prods = s.getProducts().stream()
                    .map(StreamProduct::getProduct)
                    .map(ProductDtos.ProductResponse::from)
                    .toList();
            return new StreamDetail(
                    s.getId(), s.getTitle(), s.getDescription(), s.getStatus(),
                    s.getStreamer().getId(), s.getStreamer().getDisplayName(),
                    s.getScheduledStartTime(), s.getActualStartTime(), s.getEndedAt(),
                    s.getPlaybackUrl(), s.getFeaturedProductId(), viewerCount, prods);
        }
    }
}

package com.liveshop.dto;

import com.liveshop.entity.StreamStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    /** Per-stream sales stats. */
    public record StreamStats(
            Long streamId,
            String title,
            StreamStatus status,
            String streamerDisplayName,
            Instant scheduledStartTime,
            int productCount,
            int peakViewers,
            int liveViewers,
            long ordersCount,
            long unitsSold,
            BigDecimal revenue
    ) {}

    /** Top-level admin dashboard: streams bucketed by state + stats. */
    public record AdminDashboard(
            List<StreamStats> live,
            List<StreamStats> upcoming,
            List<StreamStats> past,
            BigDecimal totalRevenue,
            long totalOrders
    ) {}
}

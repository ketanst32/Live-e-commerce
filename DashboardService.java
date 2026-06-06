package com.liveshop.service;

import com.liveshop.dto.DashboardDtos.AdminDashboard;
import com.liveshop.dto.DashboardDtos.StreamStats;
import com.liveshop.entity.Stream;
import com.liveshop.entity.StreamStatus;
import com.liveshop.realtime.ViewerTracker;
import com.liveshop.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Assembles the admin dashboard: streams bucketed by state + per-stream sales stats. */
@Service
public class DashboardService {

    private final StreamService streamService;
    private final OrderRepository orderRepository;
    private final ViewerTracker viewerTracker;

    public DashboardService(StreamService streamService,
                            OrderRepository orderRepository,
                            ViewerTracker viewerTracker) {
        this.streamService = streamService;
        this.orderRepository = orderRepository;
        this.viewerTracker = viewerTracker;
    }

    @Transactional(readOnly = true)
    public AdminDashboard build() {
        List<StreamStats> live = new ArrayList<>();
        List<StreamStats> upcoming = new ArrayList<>();
        List<StreamStats> past = new ArrayList<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        long totalOrders = 0;

        for (Stream s : streamService.allOrderedByScheduleDesc()) {
            StreamStats stats = toStats(s);
            switch (s.getStatus()) {
                case LIVE -> live.add(stats);
                case SCHEDULED -> upcoming.add(stats);
                case ENDED -> past.add(stats);
            }
            totalRevenue = totalRevenue.add(stats.revenue());
            totalOrders += stats.ordersCount();
        }
        return new AdminDashboard(live, upcoming, past, totalRevenue, totalOrders);
    }

    private StreamStats toStats(Stream s) {
        BigDecimal revenue = orderRepository.sumRevenueByStream(s.getId());
        long orders = orderRepository.countPaidOrdersByStream(s.getId());
        long units = orderRepository.countUnitsSoldByStream(s.getId());
        return new StreamStats(
                s.getId(), s.getTitle(), s.getStatus(), s.getStreamer().getDisplayName(),
                s.getScheduledStartTime(), s.getProducts().size(),
                Math.max(s.getPeakViewers(), viewerTracker.peak(s.getId())),
                viewerTracker.current(s.getId()),
                orders, units, revenue == null ? BigDecimal.ZERO : revenue);
    }
}

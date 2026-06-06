package com.liveshop.repository;

import com.liveshop.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Order> findByStreamIdOrderByCreatedAtDesc(Long streamId);

    /** Total revenue attributed to a stream (PAID orders only). */
    @Query("select coalesce(sum(o.total), 0) from Order o " +
           "where o.stream.id = :streamId and o.status = com.liveshop.entity.OrderStatus.PAID")
    BigDecimal sumRevenueByStream(Long streamId);

    /** Count of PAID orders attributed to a stream. */
    @Query("select count(o) from Order o " +
           "where o.stream.id = :streamId and o.status = com.liveshop.entity.OrderStatus.PAID")
    long countPaidOrdersByStream(Long streamId);

    /** Total units sold (sum of item quantities) attributed to a stream. */
    @Query("select coalesce(sum(i.quantity), 0) from Order o join o.items i " +
           "where o.stream.id = :streamId and o.status = com.liveshop.entity.OrderStatus.PAID")
    long countUnitsSoldByStream(Long streamId);
}

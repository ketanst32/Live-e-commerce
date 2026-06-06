package com.liveshop.repository;

import com.liveshop.entity.StreamProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StreamProductRepository extends JpaRepository<StreamProduct, Long> {
    List<StreamProduct> findByStreamIdOrderByDisplayOrderAsc(Long streamId);
    Optional<StreamProduct> findByStreamIdAndProductId(Long streamId, Long productId);
    boolean existsByStreamIdAndProductId(Long streamId, Long productId);
}

package com.liveshop.repository;

import com.liveshop.entity.Streamer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StreamerRepository extends JpaRepository<Streamer, Long> {
    Optional<Streamer> findByUserId(Long userId);
    Optional<Streamer> findByUserEmail(String email);
    boolean existsByUserId(Long userId);
}

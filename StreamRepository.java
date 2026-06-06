package com.liveshop.repository;

import com.liveshop.entity.Stream;
import com.liveshop.entity.StreamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StreamRepository extends JpaRepository<Stream, Long> {
    List<Stream> findByStatusOrderByScheduledStartTimeAsc(StreamStatus status);
    List<Stream> findByStatusOrderByScheduledStartTimeDesc(StreamStatus status);
    List<Stream> findByStreamerIdOrderByScheduledStartTimeDesc(Long streamerId);
    List<Stream> findAllByOrderByScheduledStartTimeDesc();
}

package com.liveshop.repository;

import com.liveshop.entity.StreamReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StreamReminderRepository extends JpaRepository<StreamReminder, Long> {
    Optional<StreamReminder> findByUserIdAndStreamId(Long userId, Long streamId);
    boolean existsByUserIdAndStreamId(Long userId, Long streamId);
    List<StreamReminder> findByUserId(Long userId);
    void deleteByUserIdAndStreamId(Long userId, Long streamId);
}

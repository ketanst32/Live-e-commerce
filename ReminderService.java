package com.liveshop.service;

import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.entity.Stream;
import com.liveshop.entity.StreamReminder;
import com.liveshop.entity.User;
import com.liveshop.repository.StreamReminderRepository;
import com.liveshop.repository.StreamRepository;
import com.liveshop.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Viewer reminders for scheduled streams. */
@Service
public class ReminderService {

    private final StreamReminderRepository reminderRepository;
    private final StreamRepository streamRepository;
    private final UserRepository userRepository;

    public ReminderService(StreamReminderRepository reminderRepository,
                           StreamRepository streamRepository,
                           UserRepository userRepository) {
        this.reminderRepository = reminderRepository;
        this.streamRepository = streamRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void setReminder(Long userId, Long streamId) {
        if (reminderRepository.existsByUserIdAndStreamId(userId, streamId)) return;
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Stream stream = streamRepository.findById(streamId)
                .orElseThrow(() -> new NotFoundException("Stream " + streamId + " not found"));
        reminderRepository.save(new StreamReminder(user, stream));
    }

    @Transactional
    public void removeReminder(Long userId, Long streamId) {
        reminderRepository.deleteByUserIdAndStreamId(userId, streamId);
    }

    public List<Long> myReminderStreamIds(Long userId) {
        return reminderRepository.findByUserId(userId).stream()
                .map(r -> r.getStream().getId()).toList();
    }
}

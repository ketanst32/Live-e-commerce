package com.liveshop.controller;

import com.liveshop.entity.User;
import com.liveshop.security.SecurityUtils;
import com.liveshop.service.ReminderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Endpoints scoped to the currently authenticated account. */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final ReminderService reminderService;

    public MeController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public Map<String, Object> me() {
        User u = SecurityUtils.currentUser();
        return Map.of(
                "id", u.getId(),
                "email", u.getEmail(),
                "fullName", u.getFullName(),
                "role", u.getRole());
    }

    // ---- reminders for scheduled streams ----

    @GetMapping("/reminders")
    public List<Long> myReminders() {
        return reminderService.myReminderStreamIds(SecurityUtils.currentUserId());
    }

    @PutMapping("/reminders/{streamId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setReminder(@PathVariable Long streamId) {
        reminderService.setReminder(SecurityUtils.currentUserId(), streamId);
    }

    @DeleteMapping("/reminders/{streamId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeReminder(@PathVariable Long streamId) {
        reminderService.removeReminder(SecurityUtils.currentUserId(), streamId);
    }
}

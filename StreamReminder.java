package com.liveshop.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** A viewer's reminder for a scheduled stream. One row per (user, stream). */
@Entity
@Table(name = "stream_reminders",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "stream_id"}))
public class StreamReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "stream_id", nullable = false)
    private Stream stream;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public StreamReminder() {}

    public StreamReminder(User user, Stream stream) {
        this.user = user;
        this.stream = stream;
    }

    // --- getters / setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Stream getStream() { return stream; }
    public void setStream(Stream stream) { this.stream = stream; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

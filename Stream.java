package com.liveshop.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A live shopping session. Created/scheduled by an admin and assigned to a
 * {@link Streamer}. Products are attached through {@link StreamProduct}
 * (the assignment join entity). The streamer can mark one assignment as the
 * "featured" / now-showing product via {@link #featuredProductId}.
 */
@Entity
@Table(name = "streams")
public class Stream {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "streamer_id", nullable = false)
    private Streamer streamer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StreamStatus status = StreamStatus.SCHEDULED;

    /** When the admin scheduled the stream to start. */
    @Column(nullable = false)
    private Instant scheduledStartTime;

    /** Set when the streamer actually goes live. */
    private Instant actualStartTime;

    /** Set when the stream ends. */
    private Instant endedAt;

    /**
     * The currently featured product (the "now showing this" control). Nullable.
     * Stored as a plain id to keep featured-product updates cheap to broadcast.
     */
    private Long featuredProductId;

    /** Mock/stub playback URL. Swap for a real LiveKit/HLS URL later. */
    private String playbackUrl;

    /** Peak concurrent viewers observed (for past-stream stats). Live count is in-memory. */
    @Column(nullable = false)
    private int peakViewers = 0;

    @OneToMany(mappedBy = "stream", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<StreamProduct> products = new ArrayList<>();

    // --- getters / setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Streamer getStreamer() { return streamer; }
    public void setStreamer(Streamer streamer) { this.streamer = streamer; }

    public StreamStatus getStatus() { return status; }
    public void setStatus(StreamStatus status) { this.status = status; }

    public Instant getScheduledStartTime() { return scheduledStartTime; }
    public void setScheduledStartTime(Instant scheduledStartTime) { this.scheduledStartTime = scheduledStartTime; }

    public Instant getActualStartTime() { return actualStartTime; }
    public void setActualStartTime(Instant actualStartTime) { this.actualStartTime = actualStartTime; }

    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }

    public Long getFeaturedProductId() { return featuredProductId; }
    public void setFeaturedProductId(Long featuredProductId) { this.featuredProductId = featuredProductId; }

    public String getPlaybackUrl() { return playbackUrl; }
    public void setPlaybackUrl(String playbackUrl) { this.playbackUrl = playbackUrl; }

    public int getPeakViewers() { return peakViewers; }
    public void setPeakViewers(int peakViewers) { this.peakViewers = peakViewers; }

    public List<StreamProduct> getProducts() { return products; }
    public void setProducts(List<StreamProduct> products) { this.products = products; }
}

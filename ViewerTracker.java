package com.liveshop.realtime;

import com.liveshop.dto.StreamEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks live concurrent viewers per stream, in memory.
 *
 * A viewer is counted when their STOMP session subscribes to a stream topic and
 * uncounted when the session disconnects (see {@link WebSocketEventListener}).
 * Each viewer-count change is broadcast back to the stream topic so every
 * watcher and the streamer console see the number update in real time.
 */
@Component
public class ViewerTracker {

    /** streamId -> current viewer count */
    private final Map<Long, AtomicInteger> counts = new ConcurrentHashMap<>();
    /** streamId -> peak observed this run */
    private final Map<Long, Integer> peaks = new ConcurrentHashMap<>();

    private final StreamEventPublisher publisher;

    public ViewerTracker(StreamEventPublisher publisher) {
        this.publisher = publisher;
    }

    public int join(Long streamId) {
        int count = counts.computeIfAbsent(streamId, k -> new AtomicInteger()).incrementAndGet();
        peaks.merge(streamId, count, Math::max);
        publisher.publish(streamId, StreamEvent.viewerCount(streamId, count));
        return count;
    }

    public int leave(Long streamId) {
        AtomicInteger counter = counts.get(streamId);
        if (counter == null) return 0;
        int count = Math.max(0, counter.decrementAndGet());
        publisher.publish(streamId, StreamEvent.viewerCount(streamId, count));
        return count;
    }

    public int current(Long streamId) {
        AtomicInteger counter = counts.get(streamId);
        return counter == null ? 0 : Math.max(0, counter.get());
    }

    public int peak(Long streamId) {
        return peaks.getOrDefault(streamId, 0);
    }

    /** Called when a stream ends: clears live counters (peak persisted on the entity by the service). */
    public void reset(Long streamId) {
        counts.remove(streamId);
        peaks.remove(streamId);
    }
}

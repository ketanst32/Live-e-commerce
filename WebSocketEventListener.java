package com.liveshop.realtime;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns STOMP subscribe/disconnect events into viewer join/leave calls.
 *
 * A viewer subscribing to /topic/streams/{id} is counted as watching that
 * stream; when their socket disconnects they are removed. One stream per
 * session is assumed (a viewer watches one stream at a time).
 */
@Component
public class WebSocketEventListener {

    private static final Pattern STREAM_TOPIC = Pattern.compile("/topic/streams/(\\d+)");

    private final ViewerTracker viewerTracker;

    /** sessionId -> streamId currently being watched */
    private final Map<String, Long> sessionStream = new ConcurrentHashMap<>();

    public WebSocketEventListener(ViewerTracker viewerTracker) {
        this.viewerTracker = viewerTracker;
    }

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = accessor.getDestination();
        if (destination == null) return;

        Matcher m = STREAM_TOPIC.matcher(destination);
        if (m.matches()) {
            Long streamId = Long.valueOf(m.group(1));
            String sessionId = accessor.getSessionId();
            // Avoid double-counting if the same session re-subscribes.
            if (sessionId != null && sessionStream.put(sessionId, streamId) == null) {
                viewerTracker.join(streamId);
            }
        }
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        if (sessionId == null) return;
        Long streamId = sessionStream.remove(sessionId);
        if (streamId != null) {
            viewerTracker.leave(streamId);
        }
    }
}

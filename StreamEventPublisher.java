package com.liveshop.realtime;

import com.liveshop.dto.StreamEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/** Thin wrapper around SimpMessagingTemplate for broadcasting stream events. */
@Component
public class StreamEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public StreamEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(Long streamId, StreamEvent event) {
        messagingTemplate.convertAndSend("/topic/streams/" + streamId, event);
    }
}

package com.liveshop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP-over-WebSocket setup.
 *
 *  - Clients connect at  /ws  (SockJS fallback enabled).
 *  - Server -> client broadcasts go to  /topic/streams/{streamId}.
 *  - Client -> server messages are prefixed  /app  (see StreamSocketController).
 *
 * Uses the in-memory simple broker (fine for a single instance / demo).
 * For multi-instance scaling, swap enableSimpleBroker for a relay to
 * RabbitMQ/ActiveMQ.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
}

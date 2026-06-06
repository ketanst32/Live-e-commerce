package com.liveshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Live Shopping platform.
 *
 * A live-stream e-commerce app: admins manage products/streamers and schedule
 * streams; streamers go live with assigned products; viewers watch and buy
 * featured products in real time. Real-time signals (viewer count, featured
 * product, in-stream events) ride over STOMP/WebSocket.
 */
@SpringBootApplication
@EnableScheduling
public class LiveShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(LiveShopApplication.class, args);
    }
}

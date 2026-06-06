package com.liveshop.controller;

import com.liveshop.dto.StreamDtos.StreamDetail;
import com.liveshop.dto.StreamDtos.StreamSummary;
import com.liveshop.dto.StreamerDtos.StreamerResponse;
import com.liveshop.security.SecurityUtils;
import com.liveshop.service.StreamService;
import com.liveshop.service.StreamerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Streamer console. Secured at /api/streamer/** -> ROLE_STREAMER.
 * Ownership of each stream is verified inside the service using the caller's email.
 */
@RestController
@RequestMapping("/api/streamer")
@PreAuthorize("hasRole('STREAMER')")
public class StreamerController {

    private final StreamService streamService;
    private final StreamerService streamerService;

    public StreamerController(StreamService streamService, StreamerService streamerService) {
        this.streamService = streamService;
        this.streamerService = streamerService;
    }

    private String email() {
        return SecurityUtils.currentUserDetails().getUsername();
    }

    /** The logged-in streamer's own profile (incl. approval status). */
    @GetMapping("/me")
    public StreamerResponse me() {
        return StreamerResponse.from(streamerService.getByUserEmail(email()));
    }

    /** Streams assigned to the logged-in streamer. */
    @GetMapping("/streams")
    public List<StreamSummary> myStreams() {
        Long streamerId = streamerService.getByUserEmail(email()).getId();
        return streamService.listForStreamer(streamerId);
    }

    @GetMapping("/streams/{id}")
    public StreamDetail myStream(@PathVariable Long id) {
        return streamService.getDetail(id);
    }

    /** Go live with a scheduled stream. */
    @PostMapping("/streams/{id}/go-live")
    public StreamDetail goLive(@PathVariable Long id) {
        return streamService.goLive(id, email());
    }

    /** End the live stream (moves it to "past"). */
    @PostMapping("/streams/{id}/end")
    public StreamDetail endStream(@PathVariable Long id) {
        return streamService.endStream(id, email());
    }

    /** Feature ("now showing") one product, or clear it by sending null/absent productId. */
    @PostMapping("/streams/{id}/featured")
    public StreamDetail setFeatured(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        return streamService.setFeatured(id, body.get("productId"), email());
    }
}

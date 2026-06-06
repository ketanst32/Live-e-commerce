package com.liveshop.service;

import com.liveshop.common.ApiExceptions.BadRequestException;
import com.liveshop.common.ApiExceptions.ForbiddenException;
import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.dto.StreamDtos.*;
import com.liveshop.dto.StreamEvent;
import com.liveshop.entity.*;
import com.liveshop.realtime.StreamEventPublisher;
import com.liveshop.realtime.ViewerTracker;
import com.liveshop.repository.ProductRepository;
import com.liveshop.repository.StreamProductRepository;
import com.liveshop.repository.StreamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Stream lifecycle + product assignment + featured-product control.
 *
 * Admin: schedule, assign products, delete.
 * Streamer (owner only): go live, end, set featured product.
 * Public: browse by state, get detail.
 */
@Service
public class StreamService {

    private final StreamRepository streamRepository;
    private final StreamProductRepository streamProductRepository;
    private final ProductRepository productRepository;
    private final StreamerService streamerService;
    private final ViewerTracker viewerTracker;
    private final StreamEventPublisher eventPublisher;

    public StreamService(StreamRepository streamRepository,
                         StreamProductRepository streamProductRepository,
                         ProductRepository productRepository,
                         StreamerService streamerService,
                         ViewerTracker viewerTracker,
                         StreamEventPublisher eventPublisher) {
        this.streamRepository = streamRepository;
        this.streamProductRepository = streamProductRepository;
        this.productRepository = productRepository;
        this.streamerService = streamerService;
        this.viewerTracker = viewerTracker;
        this.eventPublisher = eventPublisher;
    }

    // ---------------------------------------------------------------- reads

    public Stream getEntity(Long id) {
        return streamRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stream " + id + " not found"));
    }

    public StreamDetail getDetail(Long id) {
        Stream s = getEntity(id);
        return StreamDetail.from(s, viewerTracker.current(id));
    }

    public List<StreamSummary> browse(StreamStatus status) {
        List<Stream> streams = switch (status) {
            case LIVE -> streamRepository.findByStatusOrderByScheduledStartTimeAsc(StreamStatus.LIVE);
            case SCHEDULED -> streamRepository.findByStatusOrderByScheduledStartTimeAsc(StreamStatus.SCHEDULED);
            case ENDED -> streamRepository.findByStatusOrderByScheduledStartTimeDesc(StreamStatus.ENDED);
        };
        return streams.stream().map(this::toSummary).toList();
    }

    public List<StreamSummary> listForStreamer(Long streamerId) {
        return streamRepository.findByStreamerIdOrderByScheduledStartTimeDesc(streamerId)
                .stream().map(this::toSummary).toList();
    }

    public List<Stream> allOrderedByScheduleDesc() {
        return streamRepository.findAllByOrderByScheduledStartTimeDesc();
    }

    private StreamSummary toSummary(Stream s) {
        return new StreamSummary(
                s.getId(), s.getTitle(), s.getStatus(),
                s.getStreamer().getDisplayName(),
                s.getScheduledStartTime(), s.getActualStartTime(), s.getEndedAt(),
                s.getProducts().size(), viewerTracker.current(s.getId()));
    }

    // ---------------------------------------------------------------- admin

    @Transactional
    public StreamDetail schedule(CreateStreamRequest req) {
        Streamer streamer = streamerService.getEntity(req.streamerId());

        Stream stream = new Stream();
        stream.setTitle(req.title());
        stream.setDescription(req.description());
        stream.setStreamer(streamer);
        stream.setScheduledStartTime(req.scheduledStartTime());
        stream.setStatus(StreamStatus.SCHEDULED);
        streamRepository.save(stream);

        replaceProducts(stream, req.productIds());
        return StreamDetail.from(stream, 0);
    }

    @Transactional
    public StreamDetail assignProducts(Long streamId, List<Long> productIds) {
        Stream stream = getEntity(streamId);
        replaceProducts(stream, productIds);
        return StreamDetail.from(stream, viewerTracker.current(streamId));
    }

    private void replaceProducts(Stream stream, List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            throw new BadRequestException("A stream must have at least one assigned product");
        }
        stream.getProducts().clear();
        int order = 0;
        for (Long pid : productIds) {
            Product product = productRepository.findById(pid)
                    .orElseThrow(() -> new NotFoundException("Product " + pid + " not found"));
            stream.getProducts().add(new StreamProduct(stream, product, order++));
        }
        streamRepository.save(stream);
    }

    @Transactional
    public void delete(Long streamId) {
        Stream stream = getEntity(streamId);
        streamRepository.delete(stream);
        viewerTracker.reset(streamId);
    }

    // ------------------------------------------------------------- streamer

    /** Owner streamer goes live. Verifies ownership and approval. */
    @Transactional
    public StreamDetail goLive(Long streamId, String streamerEmail) {
        Stream stream = requireOwnedBy(streamId, streamerEmail);
        if (!stream.getStreamer().isApproved()) {
            throw new ForbiddenException("Streamer is not approved to go live");
        }
        if (stream.getStatus() == StreamStatus.ENDED) {
            throw new BadRequestException("This stream has already ended");
        }
        stream.setStatus(StreamStatus.LIVE);
        stream.setActualStartTime(Instant.now());
        // Mock playback URL — replace with a real LiveKit/HLS URL when wiring live video.
        stream.setPlaybackUrl("mock://live/stream-" + streamId);
        streamRepository.save(stream);

        eventPublisher.publish(streamId, StreamEvent.live(streamId));
        return StreamDetail.from(stream, viewerTracker.current(streamId));
    }

    @Transactional
    public StreamDetail endStream(Long streamId, String streamerEmail) {
        Stream stream = requireOwnedBy(streamId, streamerEmail);
        if (stream.getStatus() != StreamStatus.LIVE) {
            throw new BadRequestException("Only a live stream can be ended");
        }
        stream.setStatus(StreamStatus.ENDED);
        stream.setEndedAt(Instant.now());
        stream.setPeakViewers(Math.max(stream.getPeakViewers(), viewerTracker.peak(streamId)));
        stream.setFeaturedProductId(null);
        streamRepository.save(stream);

        eventPublisher.publish(streamId, StreamEvent.ended(streamId));
        viewerTracker.reset(streamId);
        return StreamDetail.from(stream, 0);
    }

    /** The "now showing this product" control. Product must be assigned to the stream. */
    @Transactional
    public StreamDetail setFeatured(Long streamId, Long productId, String streamerEmail) {
        Stream stream = requireOwnedBy(streamId, streamerEmail);
        if (stream.getStatus() != StreamStatus.LIVE) {
            throw new BadRequestException("Can only feature a product while live");
        }
        if (productId != null &&
                !streamProductRepository.existsByStreamIdAndProductId(streamId, productId)) {
            throw new BadRequestException("Product " + productId + " is not assigned to this stream");
        }
        stream.setFeaturedProductId(productId);
        streamRepository.save(stream);

        eventPublisher.publish(streamId, StreamEvent.featured(streamId, productId));
        return StreamDetail.from(stream, viewerTracker.current(streamId));
    }

    private Stream requireOwnedBy(Long streamId, String streamerEmail) {
        Stream stream = getEntity(streamId);
        Streamer streamer = streamerService.getByUserEmail(streamerEmail);
        if (!stream.getStreamer().getId().equals(streamer.getId())) {
            throw new ForbiddenException("This stream is not assigned to you");
        }
        return stream;
    }
}

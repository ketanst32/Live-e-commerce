package com.liveshop.controller;

import com.liveshop.dto.DashboardDtos.AdminDashboard;
import com.liveshop.dto.ProductDtos.ProductRequest;
import com.liveshop.dto.ProductDtos.ProductResponse;
import com.liveshop.dto.StreamDtos.*;
import com.liveshop.dto.StreamerDtos.CreateStreamerRequest;
import com.liveshop.dto.StreamerDtos.StreamerResponse;
import com.liveshop.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-only console. Secured at the path level (/api/admin/** -> ROLE_ADMIN)
 * by {@code SecurityConfig}; method-level @PreAuthorize added as defense in depth.
 */
@RestController
@RequestMapping("/api/admin")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final ProductService productService;
    private final StreamerService streamerService;
    private final StreamService streamService;
    private final DashboardService dashboardService;

    public AdminController(ProductService productService,
                           StreamerService streamerService,
                           StreamService streamService,
                           DashboardService dashboardService) {
        this.productService = productService;
        this.streamerService = streamerService;
        this.streamService = streamService;
        this.dashboardService = dashboardService;
    }

    // ----------------------------------------------------------- products

    @GetMapping("/products")
    public List<ProductResponse> listProducts() {
        return productService.listAll();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest req) {
        return productService.create(req);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return productService.update(id, req);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        productService.delete(id);
    }

    // ---------------------------------------------------------- streamers

    @GetMapping("/streamers")
    public List<StreamerResponse> listStreamers() {
        return streamerService.listAll();
    }

    @PostMapping("/streamers")
    @ResponseStatus(HttpStatus.CREATED)
    public StreamerResponse createStreamer(@Valid @RequestBody CreateStreamerRequest req) {
        return streamerService.create(req);
    }

    @PatchMapping("/streamers/{id}/approval")
    public StreamerResponse setApproval(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return streamerService.setApproved(id, Boolean.TRUE.equals(body.get("approved")));
    }

    @DeleteMapping("/streamers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStreamer(@PathVariable Long id) {
        streamerService.remove(id);
    }

    // ------------------------------------------------------------ streams

    /** Schedule a stream: streamer + date/time + assigned products (supports 4+). */
    @PostMapping("/streams")
    @ResponseStatus(HttpStatus.CREATED)
    public StreamDetail scheduleStream(@Valid @RequestBody CreateStreamRequest req) {
        return streamService.schedule(req);
    }

    /** Replace the products assigned to a stream. */
    @PutMapping("/streams/{id}/products")
    public StreamDetail assignProducts(@PathVariable Long id,
                                       @Valid @RequestBody AssignProductsRequest req) {
        return streamService.assignProducts(id, req.productIds());
    }

    @DeleteMapping("/streams/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStream(@PathVariable Long id) {
        streamService.delete(id);
    }

    // ---------------------------------------------------------- dashboard

    @GetMapping("/dashboard")
    public AdminDashboard dashboard() {
        return dashboardService.build();
    }
}

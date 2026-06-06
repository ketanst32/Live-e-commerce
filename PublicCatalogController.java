package com.liveshop.controller;

import com.liveshop.dto.ProductDtos.ProductResponse;
import com.liveshop.dto.StreamDtos.StreamDetail;
import com.liveshop.dto.StreamDtos.StreamSummary;
import com.liveshop.entity.StreamStatus;
import com.liveshop.service.ProductService;
import com.liveshop.service.StreamService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public, unauthenticated browse endpoints for products and streams.
 * Streams are browsed by state: LIVE, SCHEDULED (upcoming), ENDED (past).
 */
@RestController
@RequestMapping("/api")
public class PublicCatalogController {

    private final ProductService productService;
    private final StreamService streamService;

    public PublicCatalogController(ProductService productService, StreamService streamService) {
        this.productService = productService;
        this.streamService = streamService;
    }

    // ---- products ----

    @GetMapping("/products")
    public List<ProductResponse> products() {
        return productService.listActive();
    }

    @GetMapping("/products/{id}")
    public ProductResponse product(@PathVariable Long id) {
        return productService.get(id);
    }

    // ---- streams ----

    /** /api/streams?status=LIVE|SCHEDULED|ENDED  (defaults to LIVE). */
    @GetMapping("/streams")
    public List<StreamSummary> streams(@RequestParam(defaultValue = "LIVE") StreamStatus status) {
        return streamService.browse(status);
    }

    @GetMapping("/streams/{id}")
    public StreamDetail stream(@PathVariable Long id) {
        return streamService.getDetail(id);
    }
}

package com.liveshop.entity;

import jakarta.persistence.*;

/**
 * The product-to-stream assignment (join entity, many-to-many resolved into a
 * first-class entity so we can carry an explicit display order). A single
 * stream supports 4+ assigned products.
 */
@Entity
@Table(name = "stream_products",
       uniqueConstraints = @UniqueConstraint(columnNames = {"stream_id", "product_id"}))
public class StreamProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stream_id", nullable = false)
    private Stream stream;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** Order in which products appear in the stream's product rail. */
    @Column(nullable = false)
    private int displayOrder = 0;

    public StreamProduct() {}

    public StreamProduct(Stream stream, Product product, int displayOrder) {
        this.stream = stream;
        this.product = product;
        this.displayOrder = displayOrder;
    }

    // --- getters / setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Stream getStream() { return stream; }
    public void setStream(Stream stream) { this.stream = stream; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}

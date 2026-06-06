package com.liveshop.service;

import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.dto.ProductDtos.ProductRequest;
import com.liveshop.dto.ProductDtos.ProductResponse;
import com.liveshop.entity.Product;
import com.liveshop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Admin product-catalog CRUD + public read. */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<ProductResponse> listAll() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    public List<ProductResponse> listActive() {
        return productRepository.findByActiveTrue().stream().map(ProductResponse::from).toList();
    }

    public ProductResponse get(Long id) {
        return ProductResponse.from(getEntity(id));
    }

    public Product getEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
    }

    @Transactional
    public ProductResponse create(ProductRequest req) {
        Product p = new Product();
        apply(p, req);
        return ProductResponse.from(productRepository.save(p));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest req) {
        Product p = getEntity(id);
        apply(p, req);
        return ProductResponse.from(productRepository.save(p));
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new NotFoundException("Product " + id + " not found");
        }
        productRepository.deleteById(id);
    }

    private void apply(Product p, ProductRequest req) {
        p.setName(req.name());
        p.setDescription(req.description());
        p.setImageUrls(req.imageUrls());
        p.setPrice(req.price());
        p.setStock(req.stock());
        p.setActive(req.active() == null || req.active());
    }
}

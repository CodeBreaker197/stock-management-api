package com.dionysos.inventory.service;

import com.dionysos.inventory.dto.CreateProductRequest;
import com.dionysos.inventory.dto.ProductResponse;
import com.dionysos.inventory.exception.ApiException;
import com.dionysos.inventory.model.Product;
import com.dionysos.inventory.repository.MovementRepository;
import com.dionysos.inventory.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository, MovementRepository movementRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (request == null || request.sku() == null || request.sku().isBlank()) {
            throw ApiException.badRequest("sku обязателен и не должен быть пустым");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw ApiException.badRequest("name обязателен и не должен быть пустым");
        }

        String sku = request.sku().trim();
        String name = request.name().trim();
        if (sku.length() > 64 || name.length() > 200) {
            throw ApiException.badRequest("sku должен содержать не более 64 символов, name — не более 200");
        }
        if (productRepository.existsById(sku)) {
            throw ApiException.conflict("Товар с таким sku уже существует");
        }

        Product product = new Product(sku, name);
        try {
            productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException exception) {
            throw ApiException.conflict("Товар с таким sku уже существует");
        }
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts() {
        return productRepository.findAll(Sort.by(Sort.Direction.ASC, "sku"))
                .stream()
                .map(ProductService::toResponse)
                .toList();
    }

    private static ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getSku(), product.getName(), product.getStock());
    }
}

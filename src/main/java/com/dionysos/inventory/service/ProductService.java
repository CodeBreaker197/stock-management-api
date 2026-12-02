package com.dionysos.inventory.service;

import com.dionysos.inventory.dto.CreateProductRequest;
import com.dionysos.inventory.dto.MovementResponse;
import com.dionysos.inventory.dto.ProductResponse;
import com.dionysos.inventory.exception.ApiException;
import com.dionysos.inventory.model.Movement;
import com.dionysos.inventory.model.MovementType;
import com.dionysos.inventory.model.Product;
import com.dionysos.inventory.repository.MovementRepository;
import com.dionysos.inventory.repository.ProductRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final MovementRepository movementRepository;

    public ProductService(ProductRepository productRepository, MovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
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

    @Transactional
    public ProductResponse receive(String sku, int qty) {
        return changeStock(sku, qty, MovementType.RECEIVE);
    }

    @Transactional
    public ProductResponse ship(String sku, int qty) {
        return changeStock(sku, qty, MovementType.SHIP);
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> getHistory(String sku) {
        if (!productRepository.existsById(sku)) {
            throw ApiException.notFound("Товар с таким sku не найден");
        }
        return movementRepository.findByProduct_SkuOrderByCreatedAtAscIdAsc(sku)
                .stream()
                .map(ProductService::toMovementResponse)
                .toList();
    }

    private ProductResponse changeStock(String sku, int qty, MovementType type) {
        if (sku == null || sku.isBlank()) {
            throw ApiException.badRequest("sku обязателен");
        }
        if (qty <= 0) {
            throw ApiException.badRequest("qty должен быть целым числом больше нуля");
        }

        Product product = productRepository.findBySkuForUpdate(sku)
                .orElseThrow(() -> ApiException.notFound("Товар с таким sku не найден"));

        if (type == MovementType.RECEIVE) {
            try {
                product.setStock(Math.addExact(product.getStock(), qty));
            } catch (ArithmeticException exception) {
                throw ApiException.conflict("Итоговый остаток выходит за допустимый диапазон");
            }
        } else {
            if (product.getStock() < qty) {
                throw ApiException.conflict("Недостаточно товара на складе для списания");
            }
            product.setStock(product.getStock() - qty);
        }

        movementRepository.save(new Movement(product, type, qty, Instant.now()));
        return toResponse(product);
    }

    private static ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getSku(), product.getName(), product.getStock());
    }

    private static MovementResponse toMovementResponse(Movement movement) {
        return new MovementResponse(movement.getType().name(), movement.getQty(), movement.getCreatedAt());
    }
}
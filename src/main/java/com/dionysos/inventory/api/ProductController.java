package com.dionysos.inventory.api;

import com.dionysos.inventory.dto.CreateProductRequest;
import com.dionysos.inventory.dto.MovementResponse;
import com.dionysos.inventory.dto.ProductResponse;
import com.dionysos.inventory.dto.QuantityRequest;
import com.dionysos.inventory.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @GetMapping
    public List<ProductResponse> getProducts() {
        return productService.getProducts();
    }

    @PostMapping("/{sku}/receive")
    public ProductResponse receive(@PathVariable String sku, @Valid @RequestBody QuantityRequest request) {
        return productService.receive(sku, request.qty());
    }

    @PostMapping("/{sku}/ship")
    public ProductResponse ship(@PathVariable String sku, @Valid @RequestBody QuantityRequest request) {
        return productService.ship(sku, request.qty());
    }

    @GetMapping("/{sku}/history")
    public List<MovementResponse> getHistory(@PathVariable String sku) {
        return productService.getHistory(sku);
    }
}

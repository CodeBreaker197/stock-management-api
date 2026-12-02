package com.dionysos.inventory;

import com.dionysos.inventory.dto.ProductResponse;
import com.dionysos.inventory.exception.ApiException;
import com.dionysos.inventory.model.Movement;
import com.dionysos.inventory.model.MovementType;
import com.dionysos.inventory.model.Product;
import com.dionysos.inventory.repository.MovementRepository;
import com.dionysos.inventory.repository.ProductRepository;
import com.dionysos.inventory.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {


    @Mock
    private ProductRepository productRepository;

    @Mock
    private MovementRepository movementRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void receiveIncreasesStockAndRecordsMovement() {
        Product product = new Product("COFFEE-1", "Кофе");
        when(productRepository.findBySkuForUpdate("COFFEE-1")).thenReturn(Optional.of(product));

        ProductResponse response = productService.receive("COFFEE-1", 5);

        assertEquals(5, response.stock());
        ArgumentCaptor<Movement> captor = ArgumentCaptor.forClass(Movement.class);
        verify(movementRepository).save(captor.capture());
        assertEquals(MovementType.RECEIVE, captor.getValue().getType());
        assertEquals(5, captor.getValue().getQty());
    }

    @Test
    void shipDecreasesStockAndRecordsMovement() {
        Product product = new Product("COFFEE-1", "Кофе");
        product.setStock(5);
        when(productRepository.findBySkuForUpdate("COFFEE-1")).thenReturn(Optional.of(product));

        ProductResponse response = productService.ship("COFFEE-1", 3);

        assertEquals(2, response.stock());
        ArgumentCaptor<Movement> captor = ArgumentCaptor.forClass(Movement.class);
        verify(movementRepository).save(captor.capture());
        assertEquals(MovementType.SHIP, captor.getValue().getType());
        assertEquals(3, captor.getValue().getQty());
    }

    @Test
    void shipRejectsInsufficientStockWithoutWritingHistory() {
        Product product = new Product("COFFEE-1", "Кофе");
        product.setStock(2);
        when(productRepository.findBySkuForUpdate("COFFEE-1")).thenReturn(Optional.of(product));

        ApiException exception = assertThrows(ApiException.class,
                () -> productService.ship("COFFEE-1", 3));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals(2, product.getStock());
        verify(movementRepository, never()).save(any(Movement.class));
    }
}

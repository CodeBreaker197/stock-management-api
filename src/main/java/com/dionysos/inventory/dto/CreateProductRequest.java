package com.dionysos.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(
        @NotBlank(message = "sku не должен быть пустым")
        @Size(max = 64, message = "sku не должен быть длиннее 64 символов")
        String sku,
        @NotBlank(message = "name не должен быть пустым")
        @Size(max = 200, message = "name не должен быть длиннее 200 символов")
        String name
) {
}

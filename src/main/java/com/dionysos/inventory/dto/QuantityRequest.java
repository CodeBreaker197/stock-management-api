package com.dionysos.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record QuantityRequest(
        @NotNull(message = "qty обязателен")
        @Positive(message = "qty должен быть целым числом больше нуля")
        Integer qty
) {}

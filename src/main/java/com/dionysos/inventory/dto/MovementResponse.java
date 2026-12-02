package com.dionysos.inventory.dto;

import java.time.Instant;

public record MovementResponse(String type, int qty, Instant createdAt) {
}

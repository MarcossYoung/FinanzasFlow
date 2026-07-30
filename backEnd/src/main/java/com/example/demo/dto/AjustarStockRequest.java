package com.example.demo.dto;

import java.math.BigDecimal;

public record AjustarStockRequest(BigDecimal delta, String motivo) {
}

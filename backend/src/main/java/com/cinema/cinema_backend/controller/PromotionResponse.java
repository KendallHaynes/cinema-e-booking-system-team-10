package com.cinema.cinema_backend.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PromotionResponse(
        Long promotionId,
        String name,
        BigDecimal discountPercentage,
        LocalDate startDate,
        LocalDate endDate,
        LocalDateTime lastSentAt,
        int lastEmailsSent,
        int lastEmailFailures,
        int emailsSent,
        int emailFailures
) {
}

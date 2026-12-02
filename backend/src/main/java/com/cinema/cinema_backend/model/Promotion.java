package com.cinema.cinema_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "promotions")
public class Promotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "promotionID")
    private Long promotionId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "discountPercentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercentage;

    @Column(name = "startDate", nullable = false)
    private LocalDate startDate;

    @Column(name = "endDate", nullable = false)
    private LocalDate endDate;

    @Column(name = "lastSentAt")
    private LocalDateTime lastSentAt;

    @Column(name = "lastEmailsSent", nullable = false)
    private int lastEmailsSent;

    @Column(name = "lastEmailFailures", nullable = false)
    private int lastEmailFailures;

    protected Promotion() {
    }

    public Promotion(String name, BigDecimal discountPercentage, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.discountPercentage = discountPercentage;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public Long getPromotionId() {
        return promotionId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LocalDateTime getLastSentAt() {
        return lastSentAt;
    }

    public int getLastEmailsSent() {
        return lastEmailsSent;
    }

    public int getLastEmailFailures() {
        return lastEmailFailures;
    }

    public void recordEmailResult(int emailsSent, int emailFailures, LocalDateTime sentAt) {
        lastEmailsSent = emailsSent;
        lastEmailFailures = emailFailures;
        if (emailsSent > 0) {
            lastSentAt = sentAt;
        }
    }
}

package com.cinema.cinema_backend.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public record CheckoutRequest(
        @NotNull Long showId,
        @NotEmpty List<@NotNull Long> showSeatIds,
        @NotNull Map<String, @NotNull Integer> ticketCounts,
        @NotBlank @Email String confirmationEmail,
        Long cardId,
        PaymentCardRequest newCard
) {}

package com.cinema.cinema_backend.pattern;

import com.cinema.cinema_backend.model.BookingTicket;
import com.cinema.cinema_backend.model.ShowSeat;
import java.math.BigDecimal;

public final class TicketFactory {
    private TicketFactory() {}
    public static BookingTicket create(String category, ShowSeat seat) {
        return new BookingTicket(category.toUpperCase(), priceFor(category), seat);
    }
    public static BigDecimal priceFor(String category) {
        return switch (category == null ? "" : category.toUpperCase()) {
            case "CHILD" -> new BigDecimal("9.00");
            case "SENIOR" -> new BigDecimal("10.50");
            default -> new BigDecimal("13.50");
        };
    }
}

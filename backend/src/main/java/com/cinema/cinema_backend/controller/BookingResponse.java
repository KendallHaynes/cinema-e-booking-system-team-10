package com.cinema.cinema_backend.controller;

import com.cinema.cinema_backend.model.Booking;
import com.cinema.cinema_backend.model.BookingTicket;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long bookingId,
        String bookingNumber,
        LocalDateTime bookingDate,
        String movieTitle,
        LocalDateTime showDateTime,
        String roomName,
        List<String> seats,
        List<TicketResponse> tickets,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal bookingFee,
        BigDecimal total,
        String paymentLastFour
) {
    public record TicketResponse(String type, BigDecimal price, String seat) {}

    public static BookingResponse from(Booking booking) {
        List<BookingTicket> source = booking.getTickets();
        List<TicketResponse> tickets = source.stream().map(t -> new TicketResponse(
                t.getTicketType(), t.getPrice(),
                t.getShowSeat().getSeat().getSeatRow() + t.getShowSeat().getSeat().getSeatNumber()
        )).toList();
        var first = source.isEmpty() ? null : source.get(0);
        var showtime = first == null ? null : first.getShowSeat().getShowtime();
        BigDecimal subtotal = source.stream().map(BookingTicket::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = subtotal.multiply(new BigDecimal("0.075")).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal fee = new BigDecimal("1.75");
        return new BookingResponse(
                booking.getBookingId(), "CES-" + booking.getBookingId(), booking.getBookingDate(),
                showtime == null ? "Unknown movie" : showtime.getMovie().getTitle(),
                showtime == null ? null : showtime.getDateTime(),
                showtime == null ? null : showtime.getShowroom().getName(),
                tickets.stream().map(TicketResponse::seat).toList(), tickets,
                subtotal, tax, fee, booking.getTotal(),
                booking.getCard().getLastFour()
        );
    }
}

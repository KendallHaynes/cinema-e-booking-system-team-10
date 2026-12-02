package com.cinema.cinema_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bookingID") private Long bookingId;
    @Column(name = "bookingDate", nullable=false) private LocalDateTime bookingDate = LocalDateTime.now();
    @Column(nullable=false, precision=10, scale=2) private BigDecimal total;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="userID", nullable=false) private User user;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="cardID", nullable=false) private PaymentCard card;
    @OneToMany(mappedBy="booking", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<BookingTicket> tickets = new ArrayList<>();
    protected Booking() {}
    public Booking(User user, PaymentCard card, BigDecimal total) { this.user=user; this.card=card; this.total=total; }
    public Long getBookingId(){return bookingId;} public LocalDateTime getBookingDate(){return bookingDate;} public BigDecimal getTotal(){return total;} public User getUser(){return user;} public PaymentCard getCard(){return card;} public List<BookingTicket> getTickets(){return tickets;} public void addTicket(BookingTicket ticket){tickets.add(ticket); ticket.setBooking(this);}
}

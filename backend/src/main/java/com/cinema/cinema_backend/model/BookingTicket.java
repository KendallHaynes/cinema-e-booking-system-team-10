package com.cinema.cinema_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="tickets", uniqueConstraints=@UniqueConstraint(name="unique_ticket_show_seat", columnNames="showSeatID"))
public class BookingTicket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ticketID") private Long ticketId;
    @Column(name="ticketType", nullable=false, length=10) private String ticketType;
    @Column(nullable=false, precision=10, scale=2) private BigDecimal price;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="bookingID", nullable=false) private Booking booking;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="showSeatID", nullable=false) private ShowSeat showSeat;
    protected BookingTicket() {}
    public BookingTicket(String ticketType, BigDecimal price, ShowSeat showSeat) { this.ticketType=ticketType; this.price=price; this.showSeat=showSeat; }
    public Long getTicketId(){return ticketId;} public String getTicketType(){return ticketType;} public BigDecimal getPrice(){return price;} public Booking getBooking(){return booking;} public ShowSeat getShowSeat(){return showSeat;} public void setBooking(Booking booking){this.booking=booking;}
}

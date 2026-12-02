package com.cinema.cinema_backend.pattern;

import com.cinema.cinema_backend.controller.BookingResponse;
import com.cinema.cinema_backend.controller.CheckoutRequest;
import com.cinema.cinema_backend.model.*;
import com.cinema.cinema_backend.repository.*;
import com.cinema.cinema_backend.service.CardEncryptionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class CheckoutFacade {
    private final UserRepository users;
    private final ShowtimeRepository shows;
    private final ShowSeatRepository showSeats;
    private final TicketRepository tickets;
    private final BookingRepository bookings;
    private final PaymentCardRepository cards;
    private final ProfileAddressRepository addresses;
    private final CardEncryptionService encryption;
    private final JavaMailSender mailSender;

    public CheckoutFacade(UserRepository users, ShowtimeRepository shows, ShowSeatRepository showSeats,
                          TicketRepository tickets, BookingRepository bookings, PaymentCardRepository cards,
                          ProfileAddressRepository addresses, CardEncryptionService encryption,
                          JavaMailSender mailSender) {
        this.users=users; this.shows=shows; this.showSeats=showSeats; this.tickets=tickets;
        this.bookings=bookings; this.cards=cards; this.addresses=addresses; this.encryption=encryption;
        this.mailSender=mailSender;
    }

    @Transactional
    public BookingResponse checkout(Long userId, CheckoutRequest request, HttpSession session) {
        User user=users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        if (!"ACTIVE".equals(user.getCustomerStatus()) && !"ADMIN".equals(user.getUserType())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot purchase tickets.");
        Showtime show=shows.findById(request.showId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Showtime not found."));
        if (request.showSeatIds().size()!=request.ticketCounts().values().stream().mapToInt(Integer::intValue).sum()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ticket count must match selected seats.");
        if (request.ticketCounts().values().stream().anyMatch(n -> n==null || n<0)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ticket quantity.");

        Set<Long> booked=tickets.findBookedShowSeatIds(request.showSeatIds());
        if (!booked.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "One or more selected seats are no longer available.");
        List<ShowSeat> seats=showSeats.findAllById(request.showSeatIds());
        if (seats.size()!=request.showSeatIds().size() || seats.stream().anyMatch(s -> !s.getShowtime().getShowId().equals(request.showId()) || !s.isAvailable())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Review your seat selection.");

        PaymentCard card=resolveCard(user, request.cardId(), request.newCard());
        List<BookingTicket> created=new ArrayList<>();
        BigDecimal subtotal=BigDecimal.ZERO;
        Map<String,Integer> counts=request.ticketCounts();
        for (String category : List.of("ADULT","CHILD","SENIOR")) {
            int count=counts.getOrDefault(category.toLowerCase(),0);
            for (int i=0;i<count;i++) {
                if (created.size()>=seats.size()) break;
                BookingTicket ticket=TicketFactory.create(category,seats.get(created.size()));
                subtotal=subtotal.add(ticket.getPrice()); created.add(ticket);
            }
        }
        if (created.size()!=seats.size()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ticket categories do not match the seat selection.");
        BigDecimal tax=subtotal.multiply(new BigDecimal("0.075")).setScale(2,RoundingMode.HALF_UP);
        BigDecimal fee=new BigDecimal("1.75");
        BigDecimal total=subtotal.add(tax).add(fee).setScale(2,RoundingMode.HALF_UP);

        Booking booking=bookings.save(new Booking(user,card,total));
        created.forEach(booking::addTicket); bookings.save(booking);

        SimpleMailMessage email=new SimpleMailMessage(); email.setFrom("noreply@cinema.local"); email.setTo(request.confirmationEmail());
        email.setSubject("CES booking confirmation - " + show.getMovie().getTitle());
        email.setText("Booking CES-"+booking.getBookingId()+" confirmed for "+show.getMovie().getTitle()+" at "+show.getDateTime()+". Total: $"+total+".");
        try { mailSender.send(email); } catch (Exception ignored) {}
        session.removeAttribute("checkoutShowId"); session.removeAttribute("checkoutEmail");
        return BookingResponse.from(booking);
    }

    private PaymentCard resolveCard(User user, Long cardId, com.cinema.cinema_backend.controller.PaymentCardRequest newCard) {
        if (cardId!=null) return cards.findByCardIdAndUser_UserId(cardId,user.getUserId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selected payment card was not found."));
        if (newCard==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Select a saved payment card or enter a new card.");
        String digits=newCard.cardNumber().replaceAll("[ -]","");
        if (!digits.matches("\\d{13,19}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter a valid card number.");
        YearMonth expiry=YearMonth.of(newCard.expirationYear(),newCard.expirationMonth());
        if (expiry.isBefore(YearMonth.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"The payment card has expired.");
        var address=addresses.findByUser_UserId(user.getUserId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Save a billing address before entering a new card."));
        String billing=String.join(", ",address.getStreet(),address.getCity(),address.getRegion(),address.getPostalCode(),address.getCountry());
        String brand=digits.startsWith("4")?"Visa":digits.startsWith("5")?"Mastercard":"Card";
        if (cards.countByUser_UserId(user.getUserId())>=3) throw new ResponseStatusException(HttpStatus.CONFLICT,"You can save up to three payment cards.");
        return cards.save(new PaymentCard(user,encryption.encrypt(digits),LocalDate.of(expiry.getYear(),expiry.getMonthValue(),1),billing,brand,digits.substring(digits.length()-4)));
    }

    @Transactional(readOnly=true)
    public List<BookingResponse> history(Long userId) { return bookings.findByUser_UserIdOrderByBookingDateDesc(userId).stream().map(BookingResponse::from).toList(); }
}

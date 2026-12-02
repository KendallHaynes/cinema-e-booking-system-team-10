package com.cinema.cinema_backend.controller;

import com.cinema.cinema_backend.pattern.CheckoutFacade;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"}, allowCredentials="true")
public class CheckoutController {
    private final CheckoutFacade checkout;
    public CheckoutController(CheckoutFacade checkout){this.checkout=checkout;}

    @PostMapping("/api/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse checkout(@Valid @RequestBody CheckoutRequest request, HttpSession session) {
        return checkout.checkout(SessionAccount.requireUserId(session),request,session);
    }

    @PostMapping("/api/bookings/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse checkoutAlias(@Valid @RequestBody CheckoutRequest request, HttpSession session) {
        return checkout.checkout(SessionAccount.requireUserId(session),request,session);
    }

    @GetMapping("/api/orders")
    public List<BookingResponse> orders(HttpSession session) {
        return checkout.history(SessionAccount.requireUserId(session));
    }

    @GetMapping("/api/bookings")
    public List<BookingResponse> bookings(HttpSession session) {
        return checkout.history(SessionAccount.requireUserId(session));
    }
}

package com.campus.errandhub.controller;

import com.campus.errandhub.dto.booking.BookingListResponse;
import com.campus.errandhub.dto.booking.BookingResponse;
import com.campus.errandhub.dto.booking.CreateBookingRequest;
import com.campus.errandhub.dto.booking.UpdateBookingStatusRequest;
import com.campus.errandhub.model.User;
import com.campus.errandhub.service.AuthenticationService;
import com.campus.errandhub.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Booking endpoints. Every one of them requires a Bearer token.
 *
 * <p>The studentId used when creating a booking comes from the token, not from
 * the request body. The vendorId comes from the service listing.</p>
 */
@RestController
@RequestMapping(path = "/api/bookings", produces = MediaType.APPLICATION_JSON_VALUE)
public class BookingController {

    private final BookingService bookingService;
    private final AuthenticationService authenticationService;

    public BookingController(BookingService bookingService,
                             AuthenticationService authenticationService) {
        this.bookingService = bookingService;
        this.authenticationService = authenticationService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @Valid @RequestBody CreateBookingRequest request) {
        User student = authenticationService.authenticate(authorization);
        return bookingService.create(student, request);
    }

    @GetMapping("/student/{id}")
    public BookingListResponse byStudent(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @PathVariable int id) {
        User actor = authenticationService.authenticate(authorization);
        return bookingService.findByStudent(actor, id);
    }

    @GetMapping("/vendor/{id}")
    public BookingListResponse byVendor(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @PathVariable int id) {
        User actor = authenticationService.authenticate(authorization);
        return bookingService.findByVendor(actor, id);
    }

    /**
     * PATCH /api/bookings/5/status  {"status":"ACCEPTED"}
     * Accept/reject/start/ready/complete/cancel all use this endpoint.
     */
    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    public BookingResponse updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @PathVariable int id,
            @Valid @RequestBody UpdateBookingStatusRequest request) {
        User actor = authenticationService.authenticate(authorization);
        return bookingService.updateStatus(actor, id, request.getStatus());
    }
}

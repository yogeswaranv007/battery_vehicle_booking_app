package com.bvbs.controller;

import com.bvbs.dto.request.BookingCreateRequest;
import com.bvbs.entity.Booking;
import com.bvbs.exception.ApiException;
import com.bvbs.security.UserPrincipal;
import com.bvbs.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final BookingService bookingService;

    public StudentController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/bookings")
    public ResponseEntity<Booking> createBooking(@RequestBody BookingCreateRequest request,
                                                 @AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Please log in to create a booking");
        }
        Booking booking = bookingService.createBooking(request, userPrincipal.getUser());
        return new ResponseEntity<>(booking, HttpStatus.CREATED);
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<Booking>> getMyBookings(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(bookingService.getMyBookings(userPrincipal.getId()));
    }
}

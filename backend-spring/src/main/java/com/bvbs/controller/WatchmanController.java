package com.bvbs.controller;

import com.bvbs.dto.request.BookingStatusUpdateRequest;
import com.bvbs.entity.Booking;
import com.bvbs.security.UserPrincipal;
import com.bvbs.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/watchman")
@PreAuthorize("hasRole('WATCHMAN')")
public class WatchmanController {

    private final BookingService bookingService;

    public WatchmanController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<Booking>> getBookings(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                     @RequestParam(value = "date", required = false) String date) {
        return ResponseEntity.ok(bookingService.getBookingsForAdminOrWatchman(userPrincipal.getUser().getRole(), date));
    }

    @PutMapping("/bookings/{id}/status")
    public ResponseEntity<Booking> updateStatus(@PathVariable("id") Long id,
                                                @RequestBody BookingStatusUpdateRequest request,
                                                @AuthenticationPrincipal UserPrincipal userPrincipal) {
        Booking booking = bookingService.updateBookingStatus(id, request, userPrincipal.getUser());
        return ResponseEntity.ok(booking);
    }
}

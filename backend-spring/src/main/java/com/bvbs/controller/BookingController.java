package com.bvbs.controller;

import com.bvbs.dto.request.BookingCreateRequest;
import com.bvbs.dto.request.BookingStatusUpdateRequest;
import com.bvbs.dto.response.LocationListDto;
import com.bvbs.entity.Booking;
import com.bvbs.exception.ApiException;
import com.bvbs.security.UserPrincipal;
import com.bvbs.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/locations/list")
    public ResponseEntity<List<LocationListDto>> listLocations() {
        return ResponseEntity.ok(bookingService.listLocations());
    }

    @GetMapping("/my-bookings")
    public ResponseEntity<List<Booking>> getMyBookings(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(bookingService.getMyBookings(userPrincipal.getId()));
    }

    @GetMapping({"", "/"})
    public ResponseEntity<List<Booking>> getAllBookings(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                        @RequestParam(value = "date", required = false) String date) {
        return ResponseEntity.ok(bookingService.getBookingsForAdminOrWatchman(userPrincipal.getUser().getRole(), date));
    }

    @PostMapping({"", "/"})
    public ResponseEntity<Booking> createBooking(@RequestBody BookingCreateRequest request,
                                                 @AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Please log in to create a booking");
        }
        Booking booking = bookingService.createBooking(request, userPrincipal.getUser());
        return new ResponseEntity<>(booking, HttpStatus.CREATED);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Booking> updateStatus(@PathVariable("id") Long id,
                                                @RequestBody BookingStatusUpdateRequest request,
                                                @AuthenticationPrincipal UserPrincipal userPrincipal) {
        Booking booking = bookingService.updateBookingStatus(id, request, userPrincipal.getUser());
        return ResponseEntity.ok(booking);
    }
}

package com.bvbs.service;

import com.bvbs.dto.request.BookingCreateRequest;
import com.bvbs.entity.Booking;
import com.bvbs.entity.User;
import com.bvbs.exception.ApiException;
import com.bvbs.repository.BookingRepository;
import com.bvbs.repository.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createBooking_SameFromAndTo_ThrowsException() {
        BookingCreateRequest request = new BookingCreateRequest();
        request.setDate("2099-12-31");
        request.setTime("10:00");
        request.setFromPlace("Library");
        request.setDestination("Library");

        User user = new User();
        user.setRole("student");
        user.setStatus("active");

        ApiException ex = assertThrows(ApiException.class, () -> bookingService.createBooking(request, user));
        assertEquals("Invalid booking", ex.getMessage());
    }

    @Test
    void createBooking_RouteConflict_ThrowsException() {
        BookingCreateRequest request = new BookingCreateRequest();
        request.setDate("2099-12-31");
        request.setTime("10:00");
        request.setFromPlace("Library");
        request.setDestination("Hostel A");

        User user = new User();
        user.setRole("student");
        user.setStatus("active");

        Booking existing = new Booking();
        when(bookingRepository.findConflictingBookings(eq(LocalDate.parse("2099-12-31")), eq("10:00"), eq("Library"), eq("Hostel A")))
                .thenReturn(Collections.singletonList(existing));

        ApiException ex = assertThrows(ApiException.class, () -> bookingService.createBooking(request, user));
        assertEquals("Route unavailable at this time", ex.getMessage());
    }
}

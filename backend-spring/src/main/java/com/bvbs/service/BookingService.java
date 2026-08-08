package com.bvbs.service;

import com.bvbs.dto.request.BookingCreateRequest;
import com.bvbs.dto.request.BookingStatusUpdateRequest;
import com.bvbs.dto.response.LocationListDto;
import com.bvbs.entity.Booking;
import com.bvbs.entity.User;
import com.bvbs.exception.ApiException;
import com.bvbs.repository.BookingRepository;
import com.bvbs.repository.LocationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

import com.bvbs.repository.UserRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final LocationRepository locationRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public BookingService(BookingRepository bookingRepository,
                          LocationRepository locationRepository,
                          UserRepository userRepository,
                          AuditLogService auditLogService) {
        this.bookingRepository = bookingRepository;
        this.locationRepository = locationRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    public List<LocationListDto> listLocations() {
        return locationRepository.findAllByOrderByNameAsc().stream()
                .map(loc -> new LocationListDto(loc.getId(), loc.getName()))
                .collect(Collectors.toList());
    }

    public List<Booking> getBookingsForAdminOrWatchman(String role, String dateStr) {
        if (!"admin".equalsIgnoreCase(role) && !"watchman".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Unauthorized");
        }

        LocalDate filterDate = null;
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                filterDate = LocalDate.parse(dateStr.trim());
            } catch (DateTimeParseException e) {
                // Ignore invalid date
            }
        }

        if ("watchman".equalsIgnoreCase(role)) {
            List<String> watchmanStatuses = Arrays.asList("pending", "approved", "in-progress", "completed");
            if (filterDate != null) {
                LocalDate finalFilterDate = filterDate;
                return bookingRepository.findByStatusInOrderByDateAscTimeAscCreatedAtDesc(watchmanStatuses)
                        .stream()
                        .filter(b -> b.getDate().equals(finalFilterDate))
                        .collect(Collectors.toList());
            }
            return bookingRepository.findByStatusInOrderByDateAscTimeAscCreatedAtDesc(watchmanStatuses);
        }

        if (filterDate != null) {
            return bookingRepository.findByDateOrderByDateAscTimeAscCreatedAtDesc(filterDate);
        }

        return bookingRepository.findAllByOrderByDateDescCreatedAtDesc();
    }

    public List<Booking> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByDateDescCreatedAtDesc(userId);
    }

    @Transactional
    public Booking createBooking(BookingCreateRequest request, User user) {
        if (!"student".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Unauthorized", "Only students can create bookings");
        }
        if (!"active".equalsIgnoreCase(user.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account deactivated", "Your account has been deactivated by the admin. Please contact the administrator.");
        }

        if (request.getFromPlace() == null || request.getDestination() == null ||
            request.getDate() == null || request.getTime() == null) {
            Map<String, String> details = new HashMap<>();
            if (request.getDate() == null) details.put("date", "Date is required");
            if (request.getTime() == null) details.put("time", "Time is required");
            if (request.getFromPlace() == null) details.put("fromPlace", "From location is required");
            if (request.getDestination() == null) details.put("destination", "To location is required");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing required fields", details);
        }

        String fromPlace = request.getFromPlace().trim();
        String destination = request.getDestination().trim();

        if (fromPlace.equalsIgnoreCase(destination)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid booking", "From and To locations cannot be the same. Please select different locations.");
        }

        LocalDate bookingDate;
        try {
            bookingDate = LocalDate.parse(request.getDate().trim());
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid date format", "Please provide a valid date in YYYY-MM-DD format");
        }

        String time = request.getTime().trim();
        if (!time.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid time format", "Time must be in HH:MM format (24-hour), e.g., 14:30 or 09:15");
        }

        LocalTime bookingTime = LocalTime.parse(time);
        LocalDateTime scheduledDateTime = LocalDateTime.of(bookingDate, bookingTime);
        if (scheduledDateTime.isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Past booking not allowed", "Booking date and time must be in the future. Please select a future date/time.");
        }

        List<Booking> conflicts = bookingRepository.findConflictingBookings(bookingDate, time, fromPlace, destination);
        if (!conflicts.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Route unavailable at this time", "The same route (from and to locations) is already booked at this time. Please choose a different time or route.");
        }

        User managedUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));

        Booking booking = new Booking(managedUser, bookingDate, time, fromPlace, destination);
        booking.setStatus("pending");
        booking.addActionHistory("created", managedUser, "Booking created by " + (managedUser.getName() != null ? managedUser.getName() : managedUser.getEmail()));

        booking = bookingRepository.save(booking);

        auditLogService.logAudit("booking_created", user, user, user.getEmail(), user.getRole(),
                "Booking created: " + fromPlace + " to " + destination + " on " + bookingDate + " at " + time, null, null, null, "success", null);

        return booking;
    }

    @Transactional
    public Booking updateBookingStatus(Long bookingId, BookingStatusUpdateRequest request, User user) {
        if (!"admin".equalsIgnoreCase(user.getRole()) && !"watchman".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Unauthorized");
        }
        if (!"active".equalsIgnoreCase(user.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account deactivated", "Your account has been deactivated by the admin. Please contact the administrator.");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        String newStatus = request.getStatus() != null ? request.getStatus().toLowerCase() : "";
        List<String> validStatuses = Arrays.asList("pending", "approved", "in-progress", "rejected", "completed");
        if (!validStatuses.contains(newStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status", "Status must be one of: pending, approved, in-progress, rejected, completed");
        }

        LocalDateTime now = LocalDateTime.now();
        String roleName = user.getRole();
        String performerName = user.getName() != null ? user.getName() : user.getEmail();

        if ("approved".equals(newStatus)) {
            booking.setApprovedBy(user);
            booking.setApprovalTime(now);
            booking.setStatus("approved");
            booking.addActionHistory("approved", user, "Booking approved by " + roleName + " " + performerName);
        } else if ("in-progress".equals(newStatus)) {
            booking.setDispatchTime(now);
            booking.setStatus("in-progress");
            booking.addActionHistory("dispatched", user, "Vehicle dispatched by " + roleName + " " + performerName);
        } else if ("completed".equals(newStatus)) {
            booking.setCompletionTime(now);
            booking.setStatus("completed");
            booking.addActionHistory("completed", user, "Booking completed by " + roleName + " " + performerName);
        } else if ("rejected".equals(newStatus)) {
            booking.setStatus("rejected");
            String rejType = (request.getRejectionType() != null && Arrays.asList("manual", "timeout").contains(request.getRejectionType())) ? request.getRejectionType() : "manual";
            booking.setRejectionType(rejType);
            if (request.getRejectionReason() != null) {
                booking.setRejectionReason(request.getRejectionReason());
            }
            booking.addActionHistory("rejected", user, "Booking rejected by " + roleName + " " + performerName);
        } else {
            booking.setStatus(newStatus);
        }

        return bookingRepository.save(booking);
    }
}

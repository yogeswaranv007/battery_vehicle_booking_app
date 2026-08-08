package com.bvbs.service;

import com.bvbs.dto.request.*;
import com.bvbs.dto.response.ApiResponse;
import com.bvbs.dto.response.AuditLogListResponse;
import com.bvbs.dto.response.UserDto;
import com.bvbs.entity.AuditLog;
import com.bvbs.entity.Booking;
import com.bvbs.entity.Location;
import com.bvbs.entity.User;
import com.bvbs.exception.ApiException;
import com.bvbs.repository.AuditLogRepository;
import com.bvbs.repository.BookingRepository;
import com.bvbs.repository.LocationRepository;
import com.bvbs.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final BookingRepository bookingRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    public AdminService(UserRepository userRepository,
                        LocationRepository locationRepository,
                        BookingRepository bookingRepository,
                        AuditLogRepository auditLogRepository,
                        PasswordEncoder passwordEncoder,
                        EmailService emailService,
                        AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.bookingRepository = bookingRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ApiResponse changePassword(ChangePasswordRequest request, User adminUser) {
        if (!passwordEncoder.matches(request.getCurrentPassword(), adminUser.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        if (request.getNewPassword().length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters long");
        }

        adminUser.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(adminUser);
        return new ApiResponse("Password updated successfully");
    }

    public List<UserDto> getUsers(String role, String status, String search) {
        String roleFilter = (role != null && Arrays.asList("student", "watchman", "admin").contains(role.toLowerCase())) ? role.toLowerCase() : null;
        String statusFilter = (status != null && Arrays.asList("active", "pending", "inactive").contains(status.toLowerCase())) ? status.toLowerCase() : null;
        String searchFilter = (search != null && !search.trim().isEmpty()) ? search.trim() : null;

        return userRepository.findUsersWithFilters(roleFilter, statusFilter, searchFilter).stream()
                .map(UserDto::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserDto createUser(UserCreateRequest request, User adminUser) {
        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@bitsathy.ac.in")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid email", "Email must end with @bitsathy.ac.in");
        }

        String role = request.getRole().toLowerCase();
        if (!Arrays.asList("student", "watchman", "admin").contains(role)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role", "Role must be student, watchman, or admin");
        }

        if (request.getPassword().length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Weak password", "Password must be at least 6 characters long");
        }

        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "User already exists", "A user with this email already exists");
        }

        if ("student".equals(role)) {
            if (request.getRegNumber() == null || request.getRegNumber().trim().isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Registration number required for students", "Format: 7376232IT286");
            }
        }

        if ("watchman".equals(role)) {
            if (request.getPhone() == null || request.getPhone().trim().isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number required for watchmen", "Please provide a valid phone number");
            }
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        if ("student".equals(role)) user.setRegNumber(request.getRegNumber().trim());
        if ("watchman".equals(role)) user.setPhone(request.getPhone().trim());
        user.setStatus("admin".equals(role) ? "active" : "pending");

        user = userRepository.save(user);
        return new UserDto(user);
    }

    @Transactional
    public UserDto updateUserStatus(Long userId, String newStatus, User adminUser) {
        String status = newStatus != null ? newStatus.toLowerCase() : "";
        if (!Arrays.asList("active", "pending", "inactive").contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status", "Status must be active, pending, or inactive");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if ("inactive".equals(status) && "admin".equalsIgnoreCase(user.getRole())) {
            long activeAdmins = userRepository.countByRoleAndStatusAndIdNot("admin", "active", user.getId());
            if (activeAdmins == 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot deactivate last admin", "At least one admin must remain active");
            }
        }

        user.setStatus(status);
        user = userRepository.save(user);
        return new UserDto(user);
    }

    @Transactional
    public UserDto updateUser(Long userId, UserUpdateRequest request, User adminUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            user.setName(request.getName().trim());
        }

        if (request.getPhone() != null && "watchman".equalsIgnoreCase(user.getRole())) {
            user.setPhone(request.getPhone().trim());
        }

        if (request.getRegNumber() != null && "student".equalsIgnoreCase(user.getRole())) {
            String reg = request.getRegNumber().trim();
            if (!reg.matches("^[0-9]{7}[A-Z]{2}[0-9]{3}$")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid registration number format", "Registration number must be in the format: 7376232IT286");
            }
            user.setRegNumber(reg);
        }

        user = userRepository.save(user);
        return new UserDto(user);
    }

    @Transactional
    public ApiResponse deleteUser(Long userId, User adminUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if ("admin".equalsIgnoreCase(user.getRole())) {
            long remainingAdmins = userRepository.countByRoleAndStatusAndIdNot("admin", "active", user.getId());
            if (remainingAdmins == 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot delete last admin", "At least one admin must remain in the system");
            }
        }

        user.setIsDeleted(true);
        user.setDeletedAt(LocalDateTime.now());
        user.setDeletedBy(adminUser);
        userRepository.save(user);

        return new ApiResponse("User deleted successfully (soft deleted)", "Booking history preserved for audit purposes");
    }

    public List<Location> getLocations() {
        return locationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Location createLocation(LocationCreateRequest request, User adminUser) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Location name is required");
        }

        String name = request.getName().trim();
        if (locationRepository.existsByName(name)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Location already exists");
        }

        Location location = new Location(name, request.getDescription() != null ? request.getDescription().trim() : "", adminUser);
        return locationRepository.save(location);
    }

    @Transactional
    public Location updateLocation(Long locationId, LocationCreateRequest request, User adminUser) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Location name is required");
        }

        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found"));

        String name = request.getName().trim();
        if (locationRepository.existsByNameAndIdNot(name, locationId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Location name already exists");
        }

        location.setName(name);
        location.setDescription(request.getDescription() != null ? request.getDescription().trim() : "");
        return locationRepository.save(location);
    }

    @Transactional
    public ApiResponse deleteLocation(Long locationId) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found"));
        locationRepository.delete(location);
        return new ApiResponse("Location deleted successfully");
    }

    @Transactional
    public Booking approveBooking(Long bookingId, User adminUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!"pending".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only pending bookings can be approved");
        }

        LocalDateTime now = LocalDateTime.now();
        booking.setStatus("approved");
        booking.setApprovedBy(adminUser);
        booking.setApprovalTime(now);
        booking.addActionHistory("approved", adminUser, "Booking approved by admin " + (adminUser.getName() != null ? adminUser.getName() : adminUser.getEmail()));

        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking dispatchBooking(Long bookingId, User adminUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!"approved".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only approved bookings can be dispatched");
        }

        LocalDateTime now = LocalDateTime.now();
        booking.setStatus("in-progress");
        booking.setDispatchTime(now);
        booking.addActionHistory("dispatched", adminUser, "Vehicle dispatched by admin " + (adminUser.getName() != null ? adminUser.getName() : adminUser.getEmail()));

        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking completeBooking(Long bookingId, User adminUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!"in-progress".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only in-progress bookings can be completed");
        }

        LocalDateTime now = LocalDateTime.now();
        booking.setStatus("completed");
        booking.setCompletionTime(now);
        booking.addActionHistory("completed", adminUser, "Booking completed by admin " + (adminUser.getName() != null ? adminUser.getName() : adminUser.getEmail()));

        return bookingRepository.save(booking);
    }

    @Transactional
    public Map<String, Object> deleteBooking(Long bookingId, User adminUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        bookingRepository.delete(booking);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Booking deleted successfully");
        return response;
    }

    @Transactional
    public Booking editBooking(Long bookingId, BookingEditRequest request, User adminUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));

        List<String> changes = new ArrayList<>();

        if (request.getFromPlace() != null && request.getDestination() != null &&
            request.getFromPlace().equalsIgnoreCase(request.getDestination())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Location Selection", "Pickup and destination locations must be different");
        }

        if (request.getDate() != null && !request.getDate().equals(booking.getDate().toString())) {
            try {
                booking.setDate(LocalDate.parse(request.getDate()));
                changes.add("date changed to " + request.getDate());
            } catch (DateTimeParseException e) {
                // Ignore
            }
        }

        if (request.getTime() != null && !request.getTime().equals(booking.getTime())) {
            booking.setTime(request.getTime());
            changes.add("time changed to " + request.getTime());
        }

        if (request.getFromPlace() != null && !request.getFromPlace().equals(booking.getFromPlace())) {
            booking.setFromPlace(request.getFromPlace());
            changes.add("pickup location changed to " + request.getFromPlace());
        }

        if (request.getDestination() != null && !request.getDestination().equals(booking.getDestination())) {
            booking.setDestination(request.getDestination());
            changes.add("destination changed to " + request.getDestination());
        }

        if (request.getStatus() != null && !request.getStatus().equals(booking.getStatus())) {
            booking.setStatus(request.getStatus());
            changes.add("status changed to " + request.getStatus());
            LocalDateTime now = LocalDateTime.now();
            if ("approved".equals(request.getStatus()) && booking.getApprovalTime() == null) {
                booking.setApprovalTime(now);
                booking.setApprovedBy(adminUser);
            } else if ("in-progress".equals(request.getStatus()) && booking.getDispatchTime() == null) {
                booking.setDispatchTime(now);
            } else if ("completed".equals(request.getStatus()) && booking.getCompletionTime() == null) {
                booking.setCompletionTime(now);
            }
        }

        if (request.getAssignedWatchman() != null && !request.getAssignedWatchman().isEmpty()) {
            try {
                Long watchmanId = Long.parseLong(request.getAssignedWatchman());
                userRepository.findById(watchmanId).ifPresent(w -> {
                    if ("watchman".equalsIgnoreCase(w.getRole())) {
                        booking.setApprovedBy(w);
                        changes.add("watchman assigned: " + w.getName());
                    }
                });
            } catch (NumberFormatException e) {
                // Ignore
            }
        }

        if (!changes.isEmpty()) {
            booking.addActionHistory("edited", adminUser, "Booking edited by admin " + (adminUser.getName() != null ? adminUser.getName() : adminUser.getEmail()) + ": " + String.join(", ", changes));
        }

        return bookingRepository.save(booking);
    }

    public List<Booking> getFilteredBookings(Long userId, Long watchmanId, String status, String startDateStr, String endDateStr) {
        LocalDate startDate = null;
        LocalDate endDate = null;
        if (startDateStr != null && !startDateStr.isEmpty()) {
            try { startDate = LocalDate.parse(startDateStr); } catch (DateTimeParseException e) {}
        }
        if (endDateStr != null && !endDateStr.isEmpty()) {
            try { endDate = LocalDate.parse(endDateStr); } catch (DateTimeParseException e) {}
        }

        return bookingRepository.findFilteredBookings(userId, watchmanId, status, startDate, endDate);
    }

    @Transactional
    public Map<String, Object> deactivateUser(Long userId, Map<String, String> body, String ipAddress, String userAgent, User adminUser) {
        if (userId.equals(adminUser.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot deactivate yourself", "You cannot deactivate your own admin account");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if ("admin".equalsIgnoreCase(user.getRole())) {
            long count = userRepository.countByRoleAndIsDeletedFalse("admin");
            if (count <= 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot deactivate last admin", "At least one admin must remain active");
            }
        }

        String reason = body != null ? body.get("reason") : "No reason provided";
        user.setStatus("inactive");
        userRepository.save(user);

        auditLogService.logAudit("user_deactivated", user, adminUser, user.getEmail(), user.getRole(),
                "User " + user.getName() + " (" + user.getEmail() + ") has been deactivated", reason, ipAddress, userAgent, "success", null);

        emailService.sendDeactivationEmail(user.getEmail(), user.getName());

        Map<String, Object> res = new HashMap<>();
        res.put("message", "User deactivated successfully");
        res.put("user", new UserDto(user));
        return res;
    }

    @Transactional
    public Map<String, Object> activateUser(Long userId, String ipAddress, String userAgent, User adminUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        user.setStatus("active");
        userRepository.save(user);

        auditLogService.logAudit("user_activated", user, adminUser, user.getEmail(), user.getRole(),
                "User " + user.getName() + " (" + user.getEmail() + ") has been activated", null, ipAddress, userAgent, "success", null);

        emailService.sendActivationEmail(user.getEmail(), user.getName());

        Map<String, Object> res = new HashMap<>();
        res.put("message", "User activated successfully");
        res.put("user", new UserDto(user));
        return res;
    }

    public AuditLogListResponse getAuditLogs(Long userId, String action, String email, int limit, int skip) {
        int pageNumber = skip / (limit > 0 ? limit : 100);
        Page<AuditLog> page = auditLogRepository.findFilteredAuditLogs(userId, action, email, PageRequest.of(pageNumber, limit > 0 ? limit : 100));

        return new AuditLogListResponse(page.getContent(), page.getTotalElements(), limit, skip);
    }
}

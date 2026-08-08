package com.bvbs.controller;

import com.bvbs.dto.request.*;
import com.bvbs.dto.response.ApiResponse;
import com.bvbs.dto.response.AuditLogListResponse;
import com.bvbs.dto.response.UserDto;
import com.bvbs.entity.Booking;
import com.bvbs.entity.Location;
import com.bvbs.security.UserPrincipal;
import com.bvbs.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse> changePassword(@RequestBody ChangePasswordRequest request,
                                                      @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.changePassword(request, userPrincipal.getUser()));
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> getUsers(@RequestParam(value = "role", required = false) String role,
                                                  @RequestParam(value = "status", required = false) String status,
                                                  @RequestParam(value = "search", required = false) String search) {
        return ResponseEntity.ok(adminService.getUsers(role, status, search));
    }

    @PostMapping("/users/create")
    public ResponseEntity<UserDto> createUser(@RequestBody UserCreateRequest request,
                                              @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return new ResponseEntity<>(adminService.createUser(request, userPrincipal.getUser()), HttpStatus.CREATED);
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<UserDto> updateUserStatus(@PathVariable("id") Long id,
                                                    @RequestBody Map<String, String> body,
                                                    @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, body.get("status"), userPrincipal.getUser()));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserDto> updateUser(@PathVariable("id") Long id,
                                              @RequestBody UserUpdateRequest request,
                                              @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.updateUser(id, request, userPrincipal.getUser()));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse> deleteUser(@PathVariable("id") Long id,
                                                  @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.deleteUser(id, userPrincipal.getUser()));
    }

    @PutMapping("/users/{id}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivateUser(@PathVariable("id") Long id,
                                                              @RequestBody(required = false) Map<String, String> body,
                                                              HttpServletRequest httpRequest,
                                                              @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.deactivateUser(id, body, httpRequest.getRemoteAddr(), httpRequest.getHeader("User-Agent"), userPrincipal.getUser()));
    }

    @PutMapping("/users/{id}/activate")
    public ResponseEntity<Map<String, Object>> activateUser(@PathVariable("id") Long id,
                                                            HttpServletRequest httpRequest,
                                                            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.activateUser(id, httpRequest.getRemoteAddr(), httpRequest.getHeader("User-Agent"), userPrincipal.getUser()));
    }

    @GetMapping("/locations")
    public ResponseEntity<List<Location>> getLocations() {
        return ResponseEntity.ok(adminService.getLocations());
    }

    @PostMapping("/locations")
    public ResponseEntity<Location> createLocation(@RequestBody LocationCreateRequest request,
                                                   @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return new ResponseEntity<>(adminService.createLocation(request, userPrincipal.getUser()), HttpStatus.CREATED);
    }

    @PutMapping("/locations/{id}")
    public ResponseEntity<Location> updateLocation(@PathVariable("id") Long id,
                                                   @RequestBody LocationCreateRequest request,
                                                   @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.updateLocation(id, request, userPrincipal.getUser()));
    }

    @DeleteMapping("/locations/{id}")
    public ResponseEntity<ApiResponse> deleteLocation(@PathVariable("id") Long id) {
        return ResponseEntity.ok(adminService.deleteLocation(id));
    }

    @PutMapping("/bookings/{id}/approve")
    public ResponseEntity<Booking> approveBooking(@PathVariable("id") Long id,
                                                  @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.approveBooking(id, userPrincipal.getUser()));
    }

    @PutMapping("/bookings/{id}/dispatch")
    public ResponseEntity<Booking> dispatchBooking(@PathVariable("id") Long id,
                                                   @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.dispatchBooking(id, userPrincipal.getUser()));
    }

    @PutMapping("/bookings/{id}/complete")
    public ResponseEntity<Booking> completeBooking(@PathVariable("id") Long id,
                                                    @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.completeBooking(id, userPrincipal.getUser()));
    }

    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Map<String, Object>> deleteBooking(@PathVariable("id") Long id,
                                                             @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.deleteBooking(id, userPrincipal.getUser()));
    }

    @PutMapping("/bookings/{id}/edit")
    public ResponseEntity<Booking> editBooking(@PathVariable("id") Long id,
                                                @RequestBody BookingEditRequest request,
                                                @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(adminService.editBooking(id, request, userPrincipal.getUser()));
    }

    @GetMapping("/bookings/filter")
    public ResponseEntity<List<Booking>> getFilteredBookings(@RequestParam(value = "userId", required = false) Long userId,
                                                             @RequestParam(value = "watchmanId", required = false) Long watchmanId,
                                                             @RequestParam(value = "status", required = false) String status,
                                                             @RequestParam(value = "startDate", required = false) String startDate,
                                                             @RequestParam(value = "endDate", required = false) String endDate) {
        return ResponseEntity.ok(adminService.getFilteredBookings(userId, watchmanId, status, startDate, endDate));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<AuditLogListResponse> getAuditLogs(@RequestParam(value = "userId", required = false) Long userId,
                                                             @RequestParam(value = "action", required = false) String action,
                                                             @RequestParam(value = "email", required = false) String email,
                                                             @RequestParam(value = "limit", defaultValue = "100") int limit,
                                                             @RequestParam(value = "skip", defaultValue = "0") int skip) {
        return ResponseEntity.ok(adminService.getAuditLogs(userId, action, email, limit, skip));
    }
}

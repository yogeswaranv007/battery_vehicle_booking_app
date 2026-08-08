package com.bvbs.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings", indexes = {
    @Index(name = "idx_booking_date", columnList = "booking_date"),
    @Index(name = "idx_booking_status", columnList = "status"),
    @Index(name = "idx_booking_user", columnList = "user_id")
})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "booking_date", nullable = false)
    private LocalDate date;

    @Column(name = "booking_time", nullable = false)
    private String time;

    @Column(name = "from_place", nullable = false)
    private String fromPlace;

    @Column(nullable = false)
    private String destination;

    @Column(nullable = false)
    private String status = "pending";

    @Column(name = "rejection_reason", columnDefinition = "TEXT", nullable = true)
    private String rejectionReason;

    @Column(name = "rejection_type", nullable = true)
    private String rejectionType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "approved_by_id", nullable = true)
    private User approvedBy;

    @Column(name = "approval_time", nullable = true)
    private LocalDateTime approvalTime;

    @Column(name = "dispatch_time", nullable = true)
    private LocalDateTime dispatchTime;

    @Column(name = "completion_time", nullable = true)
    private LocalDateTime completionTime;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<BookingActionHistory> actionHistory = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Booking() {}

    public Booking(User user, LocalDate date, String time, String fromPlace, String destination) {
        this.user = user;
        this.date = date;
        this.time = time;
        this.fromPlace = fromPlace;
        this.destination = destination;
        this.status = "pending";
    }

    public Long getId() {
        return id;
    }

    @JsonProperty("_id")
    public Long get_id() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getFromPlace() {
        return fromPlace;
    }

    public void setFromPlace(String fromPlace) {
        this.fromPlace = fromPlace;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public String getRejectionType() {
        return rejectionType;
    }

    public void setRejectionType(String rejectionType) {
        this.rejectionType = rejectionType;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(User approvedBy) {
        this.approvedBy = approvedBy;
    }

    public LocalDateTime getApprovalTime() {
        return approvalTime;
    }

    public void setApprovalTime(LocalDateTime approvalTime) {
        this.approvalTime = approvalTime;
    }

    public LocalDateTime getDispatchTime() {
        return dispatchTime;
    }

    public void setDispatchTime(LocalDateTime dispatchTime) {
        this.dispatchTime = dispatchTime;
    }

    public LocalDateTime getCompletionTime() {
        return completionTime;
    }

    public void setCompletionTime(LocalDateTime completionTime) {
        this.completionTime = completionTime;
    }

    public List<BookingActionHistory> getActionHistory() {
        return actionHistory;
    }

    public void setActionHistory(List<BookingActionHistory> actionHistory) {
        this.actionHistory = actionHistory;
    }

    public void addActionHistory(String action, User performedBy, String details) {
        BookingActionHistory history = new BookingActionHistory(this, action, performedBy, details);
        this.actionHistory.add(history);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

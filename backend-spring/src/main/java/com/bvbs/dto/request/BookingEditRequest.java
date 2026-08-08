package com.bvbs.dto.request;

public class BookingEditRequest {

    private String date;

    private String time;

    private String fromPlace;

    private String destination;

    private String status;

    private String assignedWatchman;

    public BookingEditRequest() {}

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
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

    public String getAssignedWatchman() {
        return assignedWatchman;
    }

    public void setAssignedWatchman(String assignedWatchman) {
        this.assignedWatchman = assignedWatchman;
    }
}

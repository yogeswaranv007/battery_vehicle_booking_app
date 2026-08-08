package com.bvbs.scheduler;

import com.bvbs.entity.Booking;
import com.bvbs.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
public class BookingTimeoutScheduler {

    private static final Logger logger = LoggerFactory.getLogger(BookingTimeoutScheduler.class);

    private final BookingRepository bookingRepository;

    public BookingTimeoutScheduler(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void checkBookingTimeouts() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<Booking> pendingBookings = bookingRepository.findByStatus("pending");

            int autoRejectedCount = 0;

            for (Booking booking : pendingBookings) {
                LocalDate date = booking.getDate();
                String timeStr = booking.getTime();

                try {
                    LocalTime time = LocalTime.parse(timeStr);
                    LocalDateTime scheduledDateTime = LocalDateTime.of(date, time);

                    if (now.isAfter(scheduledDateTime)) {
                        booking.setStatus("rejected");
                        booking.setRejectionReason("Time Out - No approval before scheduled time");
                        booking.setRejectionType("timeout");
                        booking.addActionHistory("rejected", booking.getUser(), "Automatically rejected by system - scheduled time passed without approval");

                        bookingRepository.save(booking);
                        autoRejectedCount++;

                        logger.info("Auto-rejected booking {} for user {} - Scheduled time: {}, Current time: {}",
                                booking.getId(), booking.getUser().getName(), scheduledDateTime, now);
                    }
                } catch (DateTimeParseException e) {
                    logger.error("Error parsing booking time '{}' for booking id {}", timeStr, booking.getId(), e);
                }
            }

            if (autoRejectedCount > 0) {
                logger.info("[{}] Auto-rejected {} bookings due to timeout", LocalDateTime.now(), autoRejectedCount);
            }
        } catch (Exception e) {
            logger.error("Error in booking timeout scheduler", e);
        }
    }
}

package com.bvbs.repository;

import com.bvbs.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByDateDescCreatedAtDesc(Long userId);

    List<Booking> findByStatusInOrderByDateAscTimeAscCreatedAtDesc(List<String> statuses);

    List<Booking> findByStatus(String status);

    List<Booking> findAllByOrderByDateDescCreatedAtDesc();

    List<Booking> findByDateOrderByDateAscTimeAscCreatedAtDesc(LocalDate date);

    @Query("SELECT b FROM Booking b WHERE b.date = :date AND b.time = :time AND b.fromPlace = :fromPlace AND b.destination = :destination AND b.status IN ('pending', 'approved', 'in-progress')")
    List<Booking> findConflictingBookings(@Param("date") LocalDate date,
                                         @Param("time") String time,
                                         @Param("fromPlace") String fromPlace,
                                         @Param("destination") String destination);

    @Query("SELECT b FROM Booking b WHERE (:userId IS NULL OR b.user.id = :userId) " +
           "AND (:approvedById IS NULL OR b.approvedBy.id = :approvedById) " +
           "AND (:status IS NULL OR b.status = :status) " +
           "AND (:startDate IS NULL OR b.date >= :startDate) " +
           "AND (:endDate IS NULL OR b.date <= :endDate) " +
           "ORDER BY b.date DESC, b.createdAt DESC")
    List<Booking> findFilteredBookings(@Param("userId") Long userId,
                                       @Param("approvedById") Long approvedById,
                                       @Param("status") String status,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate);
}

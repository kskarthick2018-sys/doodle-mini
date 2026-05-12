package com.doodle.repository;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.domain.model.TimeSlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.calendar.id = :calendarId " +
           "AND ts.startTime >= :from AND ts.endTime <= :to ORDER BY ts.startTime")
    List<TimeSlot> findByCalendarIdAndTimeRange(
            @Param("calendarId") Long calendarId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.calendar.id = :calendarId " +
           "AND ts.status = :status AND ts.startTime >= :from AND ts.endTime <= :to " +
           "ORDER BY ts.startTime")
    List<TimeSlot> findByCalendarIdAndStatusAndTimeRange(
            @Param("calendarId") Long calendarId,
            @Param("status") SlotStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.calendar.id = :calendarId " +
           "AND ts.status = :status ORDER BY ts.startTime")
    Page<TimeSlot> findByCalendarIdAndStatus(
            @Param("calendarId") Long calendarId,
            @Param("status") SlotStatus status,
            Pageable pageable);

    @Query("SELECT COUNT(ts) > 0 FROM TimeSlot ts WHERE ts.calendar.id = :calendarId " +
           "AND ts.id <> :excludeId " +
           "AND ts.startTime < :endTime AND ts.endTime > :startTime")
    boolean existsOverlappingSlot(
            @Param("calendarId") Long calendarId,
            @Param("excludeId") Long excludeId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT COUNT(ts) > 0 FROM TimeSlot ts WHERE ts.calendar.id = :calendarId " +
           "AND ts.startTime < :endTime AND ts.endTime > :startTime")
    boolean existsOverlappingSlotForNew(
            @Param("calendarId") Long calendarId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.calendar.id = :calendarId ORDER BY ts.startTime")
    Page<TimeSlot> findByCalendarId(@Param("calendarId") Long calendarId, Pageable pageable);

    Optional<TimeSlot> findByIdAndCalendarOwnerId(Long id, Long ownerId);
}

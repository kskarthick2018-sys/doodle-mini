package com.doodle.repository;

import com.doodle.domain.model.Meeting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    @Query("SELECT m FROM Meeting m JOIN FETCH m.timeSlot ts JOIN FETCH m.organizer " +
           "WHERE m.organizer.id = :organizerId ORDER BY ts.startTime")
    Page<Meeting> findByOrganizerId(@Param("organizerId") Long organizerId, Pageable pageable);

    @Query("SELECT m FROM Meeting m JOIN FETCH m.timeSlot ts " +
           "WHERE m.organizer.id = :userId OR :userId IN (SELECT p.id FROM m.participants p) " +
           "AND ts.startTime >= :from AND ts.endTime <= :to ORDER BY ts.startTime")
    List<Meeting> findMeetingsForUserInRange(
            @Param("userId") Long userId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT m FROM Meeting m JOIN FETCH m.timeSlot JOIN FETCH m.organizer " +
           "LEFT JOIN FETCH m.participants WHERE m.id = :id")
    Optional<Meeting> findByIdWithDetails(@Param("id") Long id);
}

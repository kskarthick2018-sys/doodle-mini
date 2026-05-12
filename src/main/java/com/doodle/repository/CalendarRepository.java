package com.doodle.repository;

import com.doodle.domain.model.Calendar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CalendarRepository extends JpaRepository<Calendar, Long> {

    Optional<Calendar> findByOwnerId(Long ownerId);

    @Query("SELECT c FROM Calendar c JOIN FETCH c.owner WHERE c.id = :id")
    Optional<Calendar> findByIdWithOwner(@Param("id") Long id);
}

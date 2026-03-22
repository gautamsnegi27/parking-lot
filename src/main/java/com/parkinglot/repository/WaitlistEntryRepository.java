package com.parkinglot.repository;

import com.parkinglot.model.WaitlistEntry;
import com.parkinglot.model.enums.SpotType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, String> {

    @Query("""
        SELECT w FROM WaitlistEntry w
        WHERE w.lot.lotId = :lotId
          AND w.requestedType = :spotType
          AND w.status = 'WAITING'
        ORDER BY w.enqueueTime ASC
        LIMIT 1
        """)
    Optional<WaitlistEntry> findFirstWaiting(
            @Param("lotId") String lotId,
            @Param("spotType") SpotType spotType);
}

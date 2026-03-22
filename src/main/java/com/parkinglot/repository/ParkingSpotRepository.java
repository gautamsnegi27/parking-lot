package com.parkinglot.repository;

import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.model.enums.SpotType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, String> {

    /**
     * Find nearest available spot from a given gate using SpotGateDistance mapping.
     * Issues SELECT FOR UPDATE — safe for walk-in gate entry.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM ParkingSpot s
        JOIN SpotGateDistance sgd ON sgd.spot = s
        WHERE sgd.gate.gateId = :gateId
          AND s.spotType = :spotType
          AND s.status = 'AVAILABLE'
        ORDER BY sgd.distance ASC
        LIMIT 1
        """)
    Optional<ParkingSpot> findAndLockNearestAvailable(
            @Param("gateId") String gateId,
            @Param("spotType") SpotType spotType);

    /**
     * Pessimistic lock on a specific spot by ID — used to re-verify status
     * before transitioning in the pre-booking arrival flow.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ParkingSpot s WHERE s.spotId = :spotId")
    Optional<ParkingSpot> findByIdWithLock(@Param("spotId") String spotId);

    /**
     * Counts available spots per lot — used for availability cache refresh.
     */
    @Query("""
        SELECT COUNT(s) FROM ParkingSpot s
        WHERE s.floor.lot.lotId = :lotId
          AND s.spotType = :spotType
          AND s.status = 'AVAILABLE'
        """)
    long countAvailable(@Param("lotId") String lotId, @Param("spotType") SpotType spotType);
}

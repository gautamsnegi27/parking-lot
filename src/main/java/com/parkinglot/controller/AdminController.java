package com.parkinglot.controller;

import com.parkinglot.model.enums.SpotType;
import com.parkinglot.repository.ParkingSpotRepository;
import com.parkinglot.service.SurgeConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * REST API — Admin operations.
 * In production: protect with role-based auth (@PreAuthorize("hasRole('ADMIN')")).
 *
 * POST /api/v1/admin/surge/activate     — Enable surge pricing
 * POST /api/v1/admin/surge/deactivate   — Disable surge pricing
 * GET  /api/v1/admin/availability       — Real-time spot counts per lot
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final SurgeConfig surgeConfig;
    private final ParkingSpotRepository spotRepo;

    /**
     * Activate surge pricing with a given multiplier.
     * Example: multiplier=1.5 means 50% premium on base rate.
     */
    @PostMapping("/surge/activate")
    public ResponseEntity<Map<String, Object>> activateSurge(
            @RequestParam(defaultValue = "1.5") BigDecimal multiplier) {
        surgeConfig.activateSurge(multiplier);
        return ResponseEntity.ok(Map.of(
                "surgeActive", true,
                "multiplier", multiplier
        ));
    }

    @PostMapping("/surge/deactivate")
    public ResponseEntity<Map<String, Object>> deactivateSurge() {
        surgeConfig.deactivateSurge();
        return ResponseEntity.ok(Map.of("surgeActive", false));
    }

    @GetMapping("/surge/status")
    public ResponseEntity<Map<String, Object>> surgeStatus() {
        return ResponseEntity.ok(Map.of(
                "surgeActive", surgeConfig.isSurgeActive(),
                "multiplier", surgeConfig.getMultiplier()
        ));
    }

    /**
     * Live availability count for a lot per spot type.
     * In production this should be served from Redis cache, not DB.
     */
    @GetMapping("/availability/{lotId}")
    public ResponseEntity<Map<String, Long>> availability(@PathVariable String lotId) {
        return ResponseEntity.ok(Map.of(
                "TWO_WHEELER", spotRepo.countAvailable(lotId, SpotType.TWO_WHEELER),
                "CAR",         spotRepo.countAvailable(lotId, SpotType.CAR),
                "HEAVY",       spotRepo.countAvailable(lotId, SpotType.HEAVY)
        ));
    }
}

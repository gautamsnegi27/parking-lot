package com.parkinglot.controller;

import com.parkinglot.dto.GateEntryRequest;
import com.parkinglot.dto.Receipt;
import com.parkinglot.model.Ticket;
import com.parkinglot.service.GateEntryService;
import com.parkinglot.service.GateExitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST API — Gate terminal operations.
 *
 * POST /api/v1/gates/entry       — Vehicle arrives, get a ticket
 * POST /api/v1/gates/exit/{ticketId} — Vehicle exits, get a receipt + fare
 */
@RestController
@RequestMapping("/api/v1/gates")
@RequiredArgsConstructor
public class GateController {

    private final GateEntryService entryService;
    private final GateExitService exitService;

    /**
     * Process vehicle entry.
     * Gate terminal scans plate via ANPR and calls this endpoint.
     *
     * Request:
     * {
     *   "licensePlate": "KA01AB1234",
     *   "vehicleType": "CAR",
     *   "gateId": "GATE_NORTH"
     * }
     *
     * Response 201:
     * {
     *   "ticketId": "TKT_ABC",
     *   "spotNumber": "B12",
     *   "entryTime": "...",
     *   "isPreBooked": true
     * }
     */
    @PostMapping("/entry")
    public ResponseEntity<Ticket> entry(@Valid @RequestBody GateEntryRequest request) {
        Ticket ticket = entryService.processEntry(
                request.getLicensePlate(),
                request.getVehicleType(),
                request.getGateId()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
    }

    /**
     * Process vehicle exit.
     * Driver presents ticket ID (QR code / NFC) at exit gate.
     *
     * Response 200:
     * {
     *   "ticketId": "TKT_ABC",
     *   "licensePlate": "KA01AB1234",
     *   "spotNumber": "B12",
     *   "entryTime": "...",
     *   "exitTime": "...",
     *   "parkedMinutes": 95,
     *   "fare": 100.00
     * }
     */
    @PostMapping("/exit/{ticketId}")
    public ResponseEntity<Receipt> exit(@PathVariable String ticketId) {
        Receipt receipt = exitService.processExit(ticketId);
        return ResponseEntity.ok(receipt);
    }
}

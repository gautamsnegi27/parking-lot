package com.parkinglot.service;

import com.parkinglot.event.ParkingEvents;
import com.parkinglot.exception.NoSpotAvailableException;
import com.parkinglot.exception.SpotUnavailableException;
import com.parkinglot.model.Booking;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.BookingStatus;
import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.model.enums.SpotType;
import com.parkinglot.repository.BookingRepository;
import com.parkinglot.repository.ParkingSpotRepository;
import com.parkinglot.repository.TicketRepository;
import com.parkinglot.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class GateEntryService {

    private final ParkingSpotRepository spotRepo;
    private final BookingRepository bookingRepo;
    private final TicketRepository ticketRepo;
    private final VehicleRepository vehicleRepo;
    private final SpotStatusMachine statusMachine;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Process vehicle entry at a gate.
     * - If a valid pre-booking exists, confirms it and uses the reserved spot.
     * - Otherwise, auto-assigns nearest available spot (pessimistic DB lock).
     *
     * @param licensePlate  vehicle plate scanned at gate
     * @param vehicleType   from gate scanner / ANPR
     * @param gateId        which gate the vehicle is entering
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Ticket processEntry(String licensePlate, SpotType vehicleType, String gateId) {

        Vehicle vehicle = vehicleRepo.findByLicensePlate(licensePlate)
                .orElseGet(() -> {
                    // Auto-register unknown vehicles (walk-in scenario)
                    Vehicle v = Vehicle.builder()
                            .licensePlate(licensePlate)
                            .vehicleType(vehicleType)
                            .build();
                    return vehicleRepo.save(v);
                });

        Optional<Booking> existingBooking = bookingRepo
                .findActiveBookingByLicensePlate(licensePlate, LocalDateTime.now());

        ParkingSpot spot;

        if (existingBooking.isPresent()) {
            // ── Pre-booked path ──────────────────────────────────────────────
            Booking booking = existingBooking.get();

            // Re-fetch with pessimistic lock to prevent concurrent race on same spot
            spot = spotRepo.findByIdWithLock(booking.getAssignedSpot().getSpotId())
                    .orElseThrow(() -> new SpotUnavailableException("Spot no longer exists"));

            if (spot.getStatus() != SpotStatus.RESERVED) {
                throw new SpotUnavailableException(
                        "Expected RESERVED but found " + spot.getStatus() + " for spot " + spot.getSpotId());
            }

            booking.setStatus(BookingStatus.CONFIRMED);
            bookingRepo.save(booking);

            statusMachine.transition(spot, SpotStatus.OCCUPIED);
            spotRepo.save(spot);

            Ticket ticket = buildAndSaveTicket(vehicle, spot, booking);
            eventPublisher.publishEvent(new ParkingEvents.VehicleEntryEvent(this, ticket));
            return ticket;

        } else {
            // ── Walk-in path ─────────────────────────────────────────────────
            // findAndLockNearestAvailable issues SELECT FOR UPDATE — only one
            // thread wins per spot; others queue at the DB level.
            spot = spotRepo.findAndLockNearestAvailable(gateId, vehicleType)
                    .orElseThrow(() -> new NoSpotAvailableException("Lot is full"));

            statusMachine.transition(spot, SpotStatus.OCCUPIED);
            spotRepo.save(spot);

            Ticket ticket = buildAndSaveTicket(vehicle, spot, null);
            eventPublisher.publishEvent(new ParkingEvents.VehicleEntryEvent(this, ticket));
            return ticket;
        }
    }

    private Ticket buildAndSaveTicket(Vehicle vehicle, ParkingSpot spot, Booking booking) {
        Ticket ticket = Ticket.builder()
                .vehicle(vehicle)
                .spot(spot)
                .booking(booking)
                .entryTime(LocalDateTime.now())
                .build();
        return ticketRepo.save(ticket);
    }
}

package com.parkinglot.event;

import com.parkinglot.model.WaitlistEntry;
import com.parkinglot.repository.WaitlistEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import java.util.Optional;

/**
 * Observer pattern — reacts to domain events fired after successful DB commits.
 * All listeners are @Async so failures here never roll back the triggering transaction.
 * @TransactionalEventListener(phase = AFTER_COMMIT) ensures events only fire
 * once the DB write is durably committed.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ParkingEventListener {

    private final WaitlistEntryRepository waitlistRepo;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVehicleEntry(ParkingEvents.VehicleEntryEvent event) {
        log.info("[ENTRY] Vehicle {} assigned spot {} | ticketId={}",
                event.getTicket().getVehicle().getLicensePlate(),
                event.getTicket().getSpot().getSpotNumber(),
                event.getTicket().getTicketId());
        // TODO: send SMS/push to driver with spot number
        // TODO: increment real-time availability counter in Redis
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVehicleExit(ParkingEvents.VehicleExitEvent event) {
        log.info("[EXIT] Vehicle {} | fare={} | duration={}",
                event.getTicket().getVehicle().getLicensePlate(),
                event.getTicket().getFare(),
                event.getTicket().getTicketId());

        // Notify first person on waitlist for this lot + spot type
        String lotId = event.getTicket().getSpot().getFloor().getLot().getLotId();
        var spotType = event.getTicket().getSpot().getSpotType();

        Optional<WaitlistEntry> next = waitlistRepo
                .findFirstWaiting(lotId, spotType);

        next.ifPresent(entry -> {
            entry.setStatus(WaitlistEntry.WaitlistStatus.NOTIFIED);
            waitlistRepo.save(entry);
            log.info("[WAITLIST] Notified vehicle {} — spot available in lot {}",
                    entry.getVehicle().getLicensePlate(), lotId);
            // TODO: send push notification to driver
        });
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingCreated(ParkingEvents.BookingCreatedEvent event) {
        log.info("[BOOKING] Created bookingId={} for vehicle={} spot={}",
                event.getBooking().getBookingId(),
                event.getBooking().getVehicle().getLicensePlate(),
                event.getBooking().getAssignedSpot().getSpotNumber());
        // TODO: send confirmation SMS / push with spot details and expiry time
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingExpired(ParkingEvents.BookingExpiredEvent event) {
        log.info("[BOOKING EXPIRED] bookingId={} — spot {} released",
                event.getBooking().getBookingId(),
                event.getBooking().getAssignedSpot().getSpotNumber());
        // TODO: send notification to vehicle owner that booking expired
    }
}

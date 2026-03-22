package com.parkinglot.service;

import com.parkinglot.event.ParkingEvents;
import com.parkinglot.model.Booking;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.enums.BookingStatus;
import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.repository.BookingRepository;
import com.parkinglot.repository.ParkingSpotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Runs every 60 seconds. Finds expired bookings and releases their spots.
 *
 * @SchedulerLock ensures only ONE instance of this app runs the job at a time
 * in a clustered deployment — backed by the Redis ShedLock provider.
 *
 * Processes in batches of 500 per transaction to avoid a mega-transaction
 * on crash recovery (e.g. if the job didn't run for 20 minutes).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class BookingExpiryJob {

    private final BookingRepository bookingRepo;
    private final ParkingSpotRepository spotRepo;
    private final SpotStatusMachine statusMachine;
    private final ApplicationEventPublisher eventPublisher;

    private static final int BATCH_SIZE = 500;

    @Scheduled(fixedDelay = 60_000)
    @SchedulerLock(name = "booking-expiry-job", lockAtMostFor = "PT2M", lockAtLeastFor = "PT30S")
    public void expireStaleBookings() {
        LocalDateTime now = LocalDateTime.now();
        List<Booking> expired = bookingRepo.findExpiredBookings(now);

        if (expired.isEmpty()) {
            return;
        }

        log.info("[EXPIRY JOB] Found {} expired bookings to process", expired.size());

        // Process in batches to limit transaction scope
        for (int i = 0; i < expired.size(); i += BATCH_SIZE) {
            List<Booking> batch = expired.subList(i, Math.min(i + BATCH_SIZE, expired.size()));
            processBatch(batch);
        }
    }

    @Transactional
    public void processBatch(List<Booking> batch) {
        for (Booking booking : batch) {
            try {
                ParkingSpot spot = spotRepo.findByIdWithLock(booking.getAssignedSpot().getSpotId())
                        .orElse(null);

                if (spot != null && spot.getStatus() == SpotStatus.RESERVED) {
                    statusMachine.transition(spot, SpotStatus.AVAILABLE);
                    spotRepo.save(spot);
                }

                booking.setStatus(BookingStatus.EXPIRED);
                bookingRepo.save(booking);

                eventPublisher.publishEvent(new ParkingEvents.BookingExpiredEvent(this, booking));

            } catch (Exception e) {
                log.error("[EXPIRY JOB] Failed to expire bookingId={}: {}",
                        booking.getBookingId(), e.getMessage());
                // Continue processing rest of batch — don't let one failure block others
            }
        }
        log.info("[EXPIRY JOB] Batch of {} processed", batch.size());
    }
}

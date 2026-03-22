package com.parkinglot.service;

import com.parkinglot.dto.Receipt;
import com.parkinglot.event.ParkingEvents;
import com.parkinglot.exception.TicketException;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.model.enums.TicketStatus;
import com.parkinglot.repository.ParkingSpotRepository;
import com.parkinglot.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class GateExitService {

    private final TicketRepository ticketRepo;
    private final ParkingSpotRepository spotRepo;
    private final SpotStatusMachine statusMachine;
    private final PricingStrategyFactory pricingFactory;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Process vehicle exit.
     * Calculates fare, completes ticket, releases spot.
     * VehicleExitEvent fires AFTER_COMMIT to notify waitlist.
     */
    @Transactional
    public Receipt processExit(String ticketId) {
        Ticket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new TicketException("Ticket not found: " + ticketId));

        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new TicketException("Ticket is not ACTIVE: " + ticket.getStatus());
        }

        LocalDateTime exitTime = LocalDateTime.now();
        Duration parkedDuration = Duration.between(ticket.getEntryTime(), exitTime);

        // Fare calculation via Strategy+Decorator chain
        BigDecimal fare = pricingFactory.getStrategy()
                .calculate(ticket.getSpot().getSpotType(), parkedDuration);

        // Complete the ticket
        ticket.setExitTime(exitTime);
        ticket.setFare(fare);
        ticket.setStatus(TicketStatus.COMPLETED);
        ticketRepo.save(ticket);

        // Release the spot
        ParkingSpot spot = spotRepo.findByIdWithLock(ticket.getSpot().getSpotId())
                .orElseThrow();
        statusMachine.transition(spot, SpotStatus.AVAILABLE);
        spotRepo.save(spot);

        // Observer fires after commit — triggers waitlist notification
        eventPublisher.publishEvent(new ParkingEvents.VehicleExitEvent(this, ticket));

        log.info("[EXIT] ticketId={} | plate={} | duration={}min | fare={}",
                ticketId,
                ticket.getVehicle().getLicensePlate(),
                parkedDuration.toMinutes(),
                fare);

        return new Receipt(ticket, fare, parkedDuration);
    }
}

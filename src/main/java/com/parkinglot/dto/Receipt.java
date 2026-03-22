package com.parkinglot.dto;

import com.parkinglot.model.Ticket;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Duration;

@Data
@AllArgsConstructor
public class Receipt {
    private String ticketId;
    private String licensePlate;
    private String spotNumber;
    private String entryTime;
    private String exitTime;
    private long parkedMinutes;
    private BigDecimal fare;

    public Receipt(Ticket ticket, BigDecimal fare, Duration duration) {
        this.ticketId = ticket.getTicketId();
        this.licensePlate = ticket.getVehicle().getLicensePlate();
        this.spotNumber = ticket.getSpot().getSpotNumber();
        this.entryTime = ticket.getEntryTime().toString();
        this.exitTime = ticket.getExitTime().toString();
        this.parkedMinutes = duration.toMinutes();
        this.fare = fare;
    }
}

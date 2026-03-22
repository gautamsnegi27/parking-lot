package com.parkinglot.repository;

import com.parkinglot.model.Ticket;
import com.parkinglot.model.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, String> {
    Optional<Ticket> findByVehicleLicensePlateAndStatus(String licensePlate, TicketStatus status);
}

package com.parkinglot.event;

import com.parkinglot.model.Booking;
import com.parkinglot.model.Ticket;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

public class ParkingEvents {

    @Getter
    public static class VehicleEntryEvent extends ApplicationEvent {
        private final Ticket ticket;
        public VehicleEntryEvent(Object source, Ticket ticket) {
            super(source);
            this.ticket = ticket;
        }
    }

    @Getter
    public static class VehicleExitEvent extends ApplicationEvent {
        private final Ticket ticket;
        public VehicleExitEvent(Object source, Ticket ticket) {
            super(source);
            this.ticket = ticket;
        }
    }

    @Getter
    public static class BookingCreatedEvent extends ApplicationEvent {
        private final Booking booking;
        public BookingCreatedEvent(Object source, Booking booking) {
            super(source);
            this.booking = booking;
        }
    }

    @Getter
    public static class BookingExpiredEvent extends ApplicationEvent {
        private final Booking booking;
        public BookingExpiredEvent(Object source, Booking booking) {
            super(source);
            this.booking = booking;
        }
    }
}

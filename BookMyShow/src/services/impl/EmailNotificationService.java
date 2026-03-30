package services.impl;

import models.Booking;
import services.interfaces.BookingObserver;
import services.interfaces.NotificationService;

public class EmailNotificationService implements NotificationService, BookingObserver {

    @Override
    public void notify(Booking booking, String message) {
        System.out.printf("📧 Email sent to %s: %s%n", booking.getUser().getEmail(), message);
    }

    @Override
    public void onBookingConfirmed(Booking booking) {
        notify(booking, "Your booking " + booking.getId() + " is CONFIRMED!");
    }

    @Override
    public void onBookingCancelled(Booking booking) {
        notify(booking, "Your booking " + booking.getId() + " has been CANCELLED.");
    }
}

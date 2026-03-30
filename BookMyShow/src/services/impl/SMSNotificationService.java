package services.impl;

import models.Booking;
import services.interfaces.BookingObserver;
import services.interfaces.NotificationService;

public class SMSNotificationService implements NotificationService, BookingObserver {

    @Override
    public void notify(Booking booking, String message) {
        System.out.printf("📱 SMS sent to %s: %s%n", booking.getUser().getPhone(), message);
    }

    @Override
    public void onBookingConfirmed(Booking booking) {
        notify(booking, "Booking " + booking.getId() + " CONFIRMED.");
    }

    @Override
    public void onBookingCancelled(Booking booking) {
        notify(booking, "Booking " + booking.getId() + " CANCELLED.");
    }
}

package services.interfaces;

import models.Booking;

public interface NotificationService {
    void notify(Booking booking, String message);
}

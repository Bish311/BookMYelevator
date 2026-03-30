package services.interfaces;

import models.Booking;
import models.Show;
import models.ShowSeat;
import models.User;

import java.util.List;

public interface BookingService {
    Booking createBooking(User user, Show show, List<ShowSeat> selectedSeats);
    void confirmBooking(Booking booking);
    void cancelBooking(Booking booking);
}

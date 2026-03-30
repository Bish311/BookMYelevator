package services.interfaces;

import models.Movie;
import models.Screen;
import models.Show;
import models.ShowSeat;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowService {
    Show createShow(Movie movie, Screen screen, LocalDateTime startTime, double basePrice, PricingStrategy pricingStrategy);
    List<ShowSeat> getAvailableSeats(Show show);
}

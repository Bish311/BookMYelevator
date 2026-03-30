package services.interfaces;

import models.Seat;
import models.Show;

public interface PricingStrategy {
    double calculatePrice(Seat seat, Show show, double basePrice);
}

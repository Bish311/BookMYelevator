package services.impl;

import enums.SeatType;
import models.Seat;
import models.Show;
import services.interfaces.PricingStrategy;

public class StandardPricingStrategy implements PricingStrategy {

    @Override
    public double calculatePrice(Seat seat, Show show, double basePrice) {
        double multiplier = 1.0;
        if (seat.getSeatType() == SeatType.PREMIUM) {
            multiplier = 1.5;
        } else if (seat.getSeatType() == SeatType.VIP) {
            multiplier = 2.5;
        }
        return basePrice * multiplier;
    }
}

package services.impl;

import enums.SeatStatus;
import models.Movie;
import models.Screen;
import models.Seat;
import models.Show;
import models.ShowSeat;
import services.interfaces.PricingStrategy;
import services.interfaces.ShowService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class ShowServiceImpl implements ShowService {
    private final InMemoryDataStore store = InMemoryDataStore.getInstance();
    private static final AtomicInteger showCounter = new AtomicInteger(1);
    private static final AtomicInteger showSeatCounter = new AtomicInteger(1);

    private String generateShowId() {
        return String.format("SHW-%03d", showCounter.getAndIncrement());
    }

    private String generateShowSeatId() {
        return String.format("SST-%05d", showSeatCounter.getAndIncrement());
    }

    @Override
    public Show createShow(Movie movie, Screen screen, LocalDateTime startTime, double basePrice, PricingStrategy pricingStrategy) {
        LocalDateTime endTime = startTime.plusMinutes(movie.getDurationMinutes());
        String showId = generateShowId();

        // Build ShowSeats first with a temporary null show reference,
        // then construct the Show with the seat list, then patch the back-references.
        List<ShowSeat> showSeats = new ArrayList<>();
        for (Seat seat : screen.getSeats()) {
            double price = pricingStrategy.calculatePrice(seat, null, basePrice);
            ShowSeat showSeat = new ShowSeat(generateShowSeatId(), seat, null, price, SeatStatus.AVAILABLE);
            showSeats.add(showSeat);
        }

        Show show = new Show.Builder()
                .id(showId)
                .movie(movie)
                .screen(screen)
                .startTime(startTime)
                .endTime(endTime)
                .showSeats(showSeats)
                .build();

        // Patch: set the correct show reference on every ShowSeat
        for (ShowSeat ss : showSeats) {
            ss.setShow(show);
        }

        store.showStore.put(show.getId(), show);
        return show;
    }

    @Override
    public List<ShowSeat> getAvailableSeats(Show show) {
        return show.getShowSeats().stream()
                .filter(seat -> seat.getStatus() == SeatStatus.AVAILABLE)
                .collect(Collectors.toList());
    }
}

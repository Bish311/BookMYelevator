package concurrency;

import enums.SeatStatus;
import exceptions.SeatNotAvailableException;
import models.Show;
import models.ShowSeat;
import models.User;
import services.impl.InMemoryDataStore;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SeatLockManager {
    private static final int LOCK_TIMEOUT_MINUTES = 10;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final InMemoryDataStore store = InMemoryDataStore.getInstance();

    public SeatLockManager() {
        // Start daemon to clean up expired locks every 30 seconds
        scheduler.scheduleAtFixedRate(this::unlockExpiredSeats, 0, 30, TimeUnit.SECONDS);
    }

    public boolean lockSeats(Show show, List<ShowSeat> selectedSeats, User user) {
        synchronized (show) {
            // Sort by ID is a typical deadlock prevention technique
            selectedSeats.sort(Comparator.comparing(ShowSeat::getId));

            for (ShowSeat seat : selectedSeats) {
                if (seat.getStatus() != SeatStatus.AVAILABLE) {
                    throw new SeatNotAvailableException("Seat " + seat.getId() + " is not available");
                }
            }

            LocalDateTime lockTime = LocalDateTime.now();
            for (ShowSeat seat : selectedSeats) {
                seat.setStatus(SeatStatus.LOCKED);
                seat.setLockTimestamp(lockTime);
            }
        }
        return true;
    }

    public void unlockSeats(List<ShowSeat> seats) {
        if (seats == null || seats.isEmpty()) {
            return;
        }
        Show show = seats.get(0).getShow();
        synchronized (show) {
            for (ShowSeat seat : seats) {
                if (seat.getStatus() == SeatStatus.LOCKED || seat.getStatus() == SeatStatus.BOOKED) {
                    seat.setStatus(SeatStatus.AVAILABLE);
                    seat.setLockTimestamp(null);
                }
            }
        }
    }

    private void unlockExpiredSeats() {
        LocalDateTime now = LocalDateTime.now();
        for (Show show : store.showStore.values()) {
            synchronized (show) {
                for (ShowSeat seat : show.getShowSeats()) {
                    if (seat.getStatus() == SeatStatus.LOCKED &&
                        seat.getLockTimestamp() != null &&
                        seat.getLockTimestamp().plusMinutes(LOCK_TIMEOUT_MINUTES).isBefore(now)) {
                        
                        seat.setStatus(SeatStatus.AVAILABLE);
                        seat.setLockTimestamp(null);
                        
                        // Note: In real setup, we would also find the corresponding Booking
                        // and mark it as EXPIRED. Here we just unlock the physical seats.
                    }
                }
            }
        }
    }
    
    public void shutdown() {
        scheduler.shutdownNow();
    }
}

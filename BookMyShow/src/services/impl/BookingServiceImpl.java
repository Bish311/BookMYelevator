package services.impl;

import concurrency.SeatLockManager;
import enums.BookingStatus;
import enums.SeatStatus;
import models.Booking;
import models.Show;
import models.ShowSeat;
import models.User;
import services.interfaces.BookingObserver;
import services.interfaces.BookingService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class BookingServiceImpl implements BookingService {
    private final InMemoryDataStore store = InMemoryDataStore.getInstance();
    private final SeatLockManager seatLockManager;
    private final List<BookingObserver> observers = new ArrayList<>();
    private static final AtomicInteger counter = new AtomicInteger(1);

    public BookingServiceImpl(SeatLockManager seatLockManager) {
        this.seatLockManager = seatLockManager;
    }

    public void addObserver(BookingObserver observer) {
        observers.add(observer);
    }
    
    public void removeObserver(BookingObserver observer) {
        observers.remove(observer);
    }

    private String generateId() {
        return String.format("BKG-%03d", counter.getAndIncrement());
    }

    @Override
    public Booking createBooking(User user, Show show, List<ShowSeat> selectedSeats) {
        if (selectedSeats == null || selectedSeats.isEmpty()) {
            throw new IllegalArgumentException("Must select at least one seat to book");
        }
        if (show.getStartTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot book seats for a show that has already started or is in the past");
        }

        // Defensive copy so SeatLockManager doesn't sort the user's unmodifiable list
        List<ShowSeat> seatsToLock = new ArrayList<>(selectedSeats);

        // Lock seats all-or-nothing
        seatLockManager.lockSeats(show, seatsToLock, user);

        double totalAmount = seatsToLock.stream().mapToDouble(ShowSeat::getPrice).sum();

        Booking booking = new Booking.Builder()
                .id(generateId())
                .user(user)
                .show(show)
                .bookedSeats(seatsToLock)
                .totalAmount(totalAmount)
                .status(BookingStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        store.bookingStore.put(booking.getId(), booking);
        return booking;
    }

    @Override
    public void confirmBooking(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Cannot confirm a " + booking.getStatus() + " booking");
        }

        synchronized (booking.getShow()) {
            for (ShowSeat seat : booking.getBookedSeats()) {
                // Should be LOCKED. 
                seat.setStatus(SeatStatus.BOOKED);
            }
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        
        for (BookingObserver observer : observers) {
            observer.onBookingConfirmed(booking);
        }
    }

    @Override
    public void cancelBooking(Booking booking) {
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled");
        }

        seatLockManager.unlockSeats(booking.getBookedSeats());
        booking.setStatus(BookingStatus.CANCELLED);
        
        for (BookingObserver observer : observers) {
            observer.onBookingCancelled(booking);
        }
    }
}

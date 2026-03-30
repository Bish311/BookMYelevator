import concurrency.SeatLockManager;
import enums.SeatType;
import models.Booking;
import models.Cinema;
import models.City;
import models.Movie;
import models.Screen;
import models.Seat;
import models.Show;
import models.ShowSeat;
import models.User;
import services.impl.BookingServiceImpl;
import services.impl.EmailNotificationService;
import services.impl.InMemoryDataStore;
import services.impl.PaymentServiceImpl;
import services.impl.SMSNotificationService;
import services.impl.SearchServiceImpl;
import services.impl.ShowServiceImpl;
import services.impl.StandardPricingStrategy;
import services.interfaces.PricingStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("========================================");
        System.out.println("  BookMyShow \u2014 LLD Demo");
        System.out.println("========================================");

        // --- Core Services Setup ---
        SeatLockManager seatLockManager = new SeatLockManager();
        BookingServiceImpl bookingService = new BookingServiceImpl(seatLockManager);
        ShowServiceImpl showService = new ShowServiceImpl();
        PaymentServiceImpl paymentService = new PaymentServiceImpl();
        SearchServiceImpl searchService = new SearchServiceImpl();
        InMemoryDataStore store = InMemoryDataStore.getInstance();

        // Register Observers
        bookingService.addObserver(new EmailNotificationService());
        bookingService.addObserver(new SMSNotificationService());

        // ----------------------------------------------------------------
        // Step 1: Bootstrap Data
        // ----------------------------------------------------------------
        System.out.println("\n[1] SETUP");
        List<Seat> seats = new ArrayList<>();
        // 5 rows x 10 cols -> just defining a few for demo
        for (int i = 1; i <= 5; i++) {
            seats.add(new Seat("A" + i, 1, i, SeatType.REGULAR));
        }
        for (int i = 1; i <= 5; i++) {
            seats.add(new Seat("B" + i, 2, i, SeatType.PREMIUM));
        }
        for (int i = 1; i <= 2; i++) {
            seats.add(new Seat("C" + i, 3, i, SeatType.VIP));
        }

        Screen screen1 = new Screen("SCR-1", "Screen-1", seats);
        Screen screen2 = new Screen("SCR-2", "Screen-2", new ArrayList<>());
        Cinema pvr = new Cinema("CIN-1", "PVR Phoenix", "Lower Parel", List.of(screen1, screen2));
        store.cinemaStore.put(pvr.getId(), pvr);
        System.out.println("    \u2713 Cinema: PVR Phoenix (2 screens)");

        City mumbai = new City("Mumbai", List.of(pvr));
        store.cityStore.put("Mumbai", mumbai);
        System.out.println("    \u2713 City: Mumbai");

        Movie inception = new Movie("MOV-1", "Inception", 148, "English", "Sci-Fi", LocalDate.now());
        store.movieStore.put(inception.getId(), inception);
        System.out.println("    \u2713 Movie: Inception (148 min)");

        // ----------------------------------------------------------------
        // Step 2: Create Show
        // ----------------------------------------------------------------
        System.out.println("\n[2] CREATE SHOW");
        PricingStrategy standardPricing = new StandardPricingStrategy();
        LocalDateTime showTime = LocalDateTime.now().withHour(19).withMinute(0).withSecond(0).withNano(0);
        Show show = showService.createShow(inception, screen1, showTime, 200.0, standardPricing);
        System.out.println("    \u2713 Show: Screen-1 @ " + show.getStartTime());

        // ----------------------------------------------------------------
        // Step 3: Search
        // ----------------------------------------------------------------
        System.out.println("\n[3] SEARCH");
        List<Movie> moviesInMumbai = searchService.searchMoviesByCity(mumbai);
        System.out.println("    Movies in Mumbai: [" + moviesInMumbai.get(0).getTitle() + "]");
        
        List<Show> showsForInception = searchService.getShowsForMovie(inception, mumbai, showTime.toLocalDate());
        System.out.println("    Shows for Inception: [" + showsForInception.get(0).getScreen().getName() + " @ 19:00]");

        // ----------------------------------------------------------------
        // Step 4: Booking Flow (Happy Path)
        // ----------------------------------------------------------------
        System.out.println("\n[4] BOOKING (Happy Path)");
        User bishwayan = new User("USR-1", "Bishwayan", "bishwayan@test.com", "9999999999");
        List<ShowSeat> showSeats = show.getShowSeats();
        List<ShowSeat> bishwayanSelection = List.of(showSeats.get(0), showSeats.get(1), showSeats.get(2)); // A1, A2, A3

        Booking booking1 = bookingService.createBooking(bishwayan, show, bishwayanSelection);
        System.out.println("    User: " + bishwayan.getName());
        System.out.println("    Selected: A1, A2, A3");
        System.out.println("    System locks seats. Total: rs" + booking1.getTotalAmount());
        
        paymentService.processPayment(booking1, "UPI");
        bookingService.confirmBooking(booking1);
        System.out.println("    Ticket: " + booking1.getId() + " - " + show.getMovie().getTitle());

        // ----------------------------------------------------------------
        // Step 5: Concurrency Test
        // ----------------------------------------------------------------
        System.out.println("\n[5] CONCURRENCY TEST");
        User bish2 = new User("USR-2", "Bish2", "bish2@test.com", "111");
        User bish3 = new User("USR-3", "Bish3", "bish3@test.com", "222");
        
        // Both want seat B5 (index 9)
        List<ShowSeat> targetSeat = List.of(showSeats.get(9));

        Thread tx = new Thread(() -> {
            try {
                bookingService.createBooking(bish2, show, targetSeat);
                System.out.println("    [Thread 1] Bish2 successfully locked B5.");
            } catch (Exception e) {
                System.out.println("    [Thread 1] Bish2 failed: " + e.getMessage());
            }
        });

        Thread ty = new Thread(() -> {
            try {
                Thread.sleep(10);
                bookingService.createBooking(bish3, show, targetSeat);
                System.out.println("    [Thread 2] Bish3 successfully locked B5.");
            } catch (Exception e) {
                System.out.println("    [Thread 2] Bish3 failed: " + e.getMessage());
            }
        });

        tx.start(); ty.start();
        tx.join(); ty.join();

        // ----------------------------------------------------------------
        // Step 6: Lock Expiry Test
        // ----------------------------------------------------------------
        System.out.println("\n[6] LOCK EXPIRY TEST");
        User bish4 = new User("USR-4", "Bish4", "bish4@test.com", "8888888888");
        List<ShowSeat> bish4Selection = List.of(showSeats.get(10), showSeats.get(11));

        Booking bookingBish4 = bookingService.createBooking(bish4, show, bish4Selection);
        System.out.println("    User Bish4 locks seats [C1, C2] for booking " + bookingBish4.getId() + " but never pays...");        
        bish4Selection.get(0).setLockTimestamp(LocalDateTime.now().minusMinutes(15));
        bish4Selection.get(1).setLockTimestamp(LocalDateTime.now().minusMinutes(15));

        System.out.println("    Waiting for lock expiry daemon (approx 30s)...");
        Thread.sleep(31000);
        
        boolean c1Available = showService.getAvailableSeats(show).contains(bish4Selection.get(0));
        System.out.println("    Locks expired. C1 is AVAILABLE: " + c1Available);

        // ----------------------------------------------------------------
        // Step 7: Cancellation Test
        // ----------------------------------------------------------------
        System.out.println("\n[7] CANCELLATION TEST");
        System.out.println("    Bishwayan cancels his booking...");
        bookingService.cancelBooking(booking1);
        paymentService.refundPayment(new models.Payment("PAY-REF", booking1, booking1.getTotalAmount(), "UPI", enums.PaymentStatus.COMPLETED));
        
        boolean a1Available = showService.getAvailableSeats(show).contains(showSeats.get(0));
        System.out.println("    Refund processed. A1, A2, A3 are back to AVAILABLE: " + a1Available);

        // Cleanup
        seatLockManager.shutdown();
        System.out.println("\n========================================");
        System.out.println("  Demo Complete");
        System.out.println("========================================");
    }
}

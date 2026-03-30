package services.impl;

import models.Booking;
import models.Cinema;
import models.City;
import models.Movie;
import models.Show;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryDataStore {
    private static final InMemoryDataStore INSTANCE = new InMemoryDataStore();
    
    public final Map<String, City> cityStore = new ConcurrentHashMap<>();
    public final Map<String, Cinema> cinemaStore = new ConcurrentHashMap<>();
    public final Map<String, Movie> movieStore = new ConcurrentHashMap<>();
    public final Map<String, Show> showStore = new ConcurrentHashMap<>();
    public final Map<String, Booking> bookingStore = new ConcurrentHashMap<>();
    
    private InMemoryDataStore() {}
    
    public static InMemoryDataStore getInstance() {
        return INSTANCE;
    }
}

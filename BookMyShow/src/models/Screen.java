package models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Screen {
    private final String id;
    private final String name;
    private final List<Seat> seats;

    public Screen(String id, String name, List<Seat> seats) {
        this.id = id;
        this.name = name;
        this.seats = Collections.unmodifiableList(new ArrayList<>(seats));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Seat> getSeats() {
        return seats;
    }

    @Override
    public String toString() {
        return String.format("Screen{id='%s', name='%s', seatsCount=%d}", id, name, seats.size());
    }
}

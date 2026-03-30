package models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class City {
    private final String name;
    private final List<Cinema> cinemas;

    public City(String name, List<Cinema> cinemas) {
        this.name = name;
        this.cinemas = Collections.unmodifiableList(new ArrayList<>(cinemas));
    }

    public String getName() {
        return name;
    }

    public List<Cinema> getCinemas() {
        return cinemas;
    }

    @Override
    public String toString() {
        return String.format("City{name='%s', cinemasCount=%d}", name, cinemas.size());
    }
}

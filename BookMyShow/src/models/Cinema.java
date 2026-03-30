package models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cinema {
    private final String id;
    private final String name;
    private final String address;
    private final List<Screen> screens;

    public Cinema(String id, String name, String address, List<Screen> screens) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.screens = Collections.unmodifiableList(new ArrayList<>(screens));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public List<Screen> getScreens() {
        return screens;
    }

    @Override
    public String toString() {
        return String.format("Cinema{id='%s', name='%s', screensCount=%d}", id, name, screens.size());
    }
}

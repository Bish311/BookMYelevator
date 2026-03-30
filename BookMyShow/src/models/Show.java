package models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Show {
    private final String id;
    private final Movie movie;
    private final Screen screen;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final List<ShowSeat> showSeats;

    private Show(Builder builder) {
        this.id = builder.id;
        this.movie = builder.movie;
        this.screen = builder.screen;
        this.startTime = builder.startTime;
        this.endTime = builder.endTime;
        this.showSeats = builder.showSeats != null 
            ? Collections.unmodifiableList(new ArrayList<>(builder.showSeats)) 
            : Collections.emptyList();
    }

    public String getId() {
        return id;
    }

    public Movie getMovie() {
        return movie;
    }

    public Screen getScreen() {
        return screen;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public List<ShowSeat> getShowSeats() {
        return showSeats;
    }

    @Override
    public String toString() {
        return String.format("Show{id='%s', movie='%s', screen='%s', startTime=%s}", 
            id, movie.getTitle(), screen.getName(), startTime);
    }

    public static class Builder {
        private String id;
        private Movie movie;
        private Screen screen;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private List<ShowSeat> showSeats;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder movie(Movie movie) {
            this.movie = movie;
            return this;
        }

        public Builder screen(Screen screen) {
            this.screen = screen;
            return this;
        }

        public Builder startTime(LocalDateTime startTime) {
            this.startTime = startTime;
            return this;
        }

        public Builder endTime(LocalDateTime endTime) {
            this.endTime = endTime;
            return this;
        }

        public Builder showSeats(List<ShowSeat> showSeats) {
            this.showSeats = showSeats;
            return this;
        }

        public Show build() {
            if (id == null || movie == null || screen == null || startTime == null || endTime == null) {
                throw new IllegalStateException("Missing required fields for Show.");
            }
            return new Show(this);
        }
    }
}

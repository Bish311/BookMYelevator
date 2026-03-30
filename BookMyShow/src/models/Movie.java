package models;

import java.time.LocalDate;

public class Movie {
    private final String id;
    private final String title;
    private final int durationMinutes;
    private final String language;
    private final String genre;
    private final LocalDate releaseDate;

    public Movie(String id, String title, int durationMinutes, String language, String genre, LocalDate releaseDate) {
        this.id = id;
        this.title = title;
        this.durationMinutes = durationMinutes;
        this.language = language;
        this.genre = genre;
        this.releaseDate = releaseDate;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public String getLanguage() {
        return language;
    }

    public String getGenre() {
        return genre;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    @Override
    public String toString() {
        return String.format("Movie{id='%s', title='%s', duration=%d mins}", id, title, durationMinutes);
    }
}

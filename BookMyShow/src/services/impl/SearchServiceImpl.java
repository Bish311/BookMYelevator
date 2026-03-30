package services.impl;

import models.City;
import models.Movie;
import models.Show;
import services.interfaces.SearchService;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class SearchServiceImpl implements SearchService {
    private final InMemoryDataStore store = InMemoryDataStore.getInstance();

    @Override
    public List<Movie> searchMoviesByTitle(String title) {
        return store.movieStore.values().stream()
                .filter(movie -> movie.getTitle().toLowerCase().contains(title.toLowerCase()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Movie> searchMoviesByCity(City city) {
        // Find all shows in the given city and extract movies
        return store.showStore.values().stream()
                .filter(show -> isCinemaInCity(show.getScreen().getId(), city))
                .map(Show::getMovie)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public List<Show> getShowsForMovie(Movie movie, City city, LocalDate date) {
        return store.showStore.values().stream()
                .filter(show -> show.getMovie().getId().equals(movie.getId()))
                .filter(show -> show.getStartTime().toLocalDate().equals(date))
                .filter(show -> isCinemaInCity(show.getScreen().getId(), city))
                .collect(Collectors.toList());
    }

    private boolean isCinemaInCity(String screenId, City city) {
        return city.getCinemas().stream()
                .anyMatch(cinema -> cinema.getScreens().stream()
                        .anyMatch(screen -> screen.getId().equals(screenId)));
    }
}

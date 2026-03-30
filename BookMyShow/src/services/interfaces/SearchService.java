package services.interfaces;

import models.City;
import models.Movie;
import models.Show;

import java.time.LocalDate;
import java.util.List;

public interface SearchService {
    List<Movie> searchMoviesByTitle(String title);
    List<Movie> searchMoviesByCity(City city);
    List<Show> getShowsForMovie(Movie movie, City city, LocalDate date);
}

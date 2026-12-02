package com.cinema.cinema_backend.service;

import com.cinema.cinema_backend.model.Movie;
import com.cinema.cinema_backend.controller.CreateMovieRequest;
import com.cinema.cinema_backend.repository.MovieRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.Map;

import java.util.List;

@Service
public class MovieService {

    private final MovieRepository movieRepository;

    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public List<Movie> getAllMovies() {
        return uniqueByTitle(movieRepository.findAll());
    }

    public List<Movie> searchMovies(String title) {
        return uniqueByTitle(movieRepository.findByTitleContainingIgnoreCase(title));
    }

    public List<Movie> filterByGenre(String genre) {
        return uniqueByTitle(movieRepository.findByGenreIgnoreCase(genre));
    }

    public List<Movie> getMoviesByStatus(String status) {
        return uniqueByTitle(movieRepository.findByStatus(status));
    }

    private List<Movie> uniqueByTitle(List<Movie> source) {
        Map<String, Movie> unique = new LinkedHashMap<>();
        source.forEach(movie -> {
            if (movie.getTitle() != null) {
                unique.putIfAbsent(movie.getTitle().trim().toLowerCase(), movie);
            }
        });
        return List.copyOf(unique.values());
    }

    public Movie getMovieById(Long id) {
        return movieRepository.findById(id).orElse(null);
    }

    public Movie createMovie(CreateMovieRequest request) {
        String title = request.title().trim();
        boolean duplicate = movieRepository.findAll().stream()
                .anyMatch(movie -> movie.getTitle() != null
                        && movie.getTitle().trim().equalsIgnoreCase(title));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A movie with this title already exists.");
        }

        Movie movie = new Movie();
        movie.setTitle(title);
        movie.setGenre(request.genre().trim());
        movie.setRating(blankToNull(request.rating()));
        movie.setDescription(request.description().trim());
        movie.setPosterUrl(blankToNull(request.posterUrl()));
        movie.setTrailerUrl(blankToNull(request.trailerUrl()));
        movie.setStatus(request.status());
        movie.setDirector(blankToNull(request.director()));
        movie.setCast(blankToNull(request.cast()));
        movie.setProducer(blankToNull(request.producer()));
        return movieRepository.save(movie);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
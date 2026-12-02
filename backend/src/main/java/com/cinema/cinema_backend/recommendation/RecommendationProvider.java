package com.cinema.cinema_backend.recommendation;

import com.cinema.cinema_backend.model.Movie;
import java.util.List;

public interface RecommendationProvider {
    List<Movie> recommend(Long userId, int limit);
}

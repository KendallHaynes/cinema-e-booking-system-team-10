package com.cinema.cinema_backend.recommendation;

import com.cinema.cinema_backend.model.Movie;
import com.cinema.cinema_backend.repository.FavoriteRepository;
import com.cinema.cinema_backend.repository.MovieRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@Profile("local-recommendations")
public class LocalRecommendationAdapter implements RecommendationProvider {
    private final FavoriteRepository favorites;
    private final MovieRepository movies;

    public LocalRecommendationAdapter(FavoriteRepository favorites, MovieRepository movies) {
        this.favorites=favorites; this.movies=movies;
    }

    @Override
    public List<Movie> recommend(Long userId, int limit) {
        Map<String,Integer> genreScores=new HashMap<>();
        favorites.findAllByUser_UserIdOrderByDateAddedDesc(userId).forEach(f -> {
            String genre=f.getMovie().getGenre();
            if (genre!=null) genreScores.merge(genre.toLowerCase(),3,Integer::sum);
        });
        List<Movie> candidates=movies.findAll();
        candidates.sort((a,b) -> Integer.compare(score(b,genreScores),score(a,genreScores)));
        LinkedHashSet<Movie> result=new LinkedHashSet<>();
        for (Movie movie:candidates) { if (!favorites.existsByUser_UserIdAndMovie_MovieId(userId,movie.getMovieId())) result.add(movie); if (result.size()>=Math.max(1,limit)) break; }
        return result.stream().limit(Math.max(1,limit)).toList();
    }

    private int score(Movie movie, Map<String,Integer> scores) {
        return movie.getGenre()==null ? 0 : scores.getOrDefault(movie.getGenre().toLowerCase(),0);
    }
}

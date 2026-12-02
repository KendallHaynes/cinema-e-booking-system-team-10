package com.cinema.cinema_backend.controller;

import com.cinema.cinema_backend.model.Movie;
import com.cinema.cinema_backend.recommendation.RecommendationProvider;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"}, allowCredentials="true")
public class RecommendationController {
    private final RecommendationProvider provider;
    public RecommendationController(RecommendationProvider provider){this.provider=provider;}

    @GetMapping
    public List<Movie> recommendations(@RequestParam(defaultValue="3") int limit, HttpSession session) {
        Long userId=SessionAccount.requireUserId(session);
        return provider.recommend(userId,Math.min(3,Math.max(1,limit)));
    }
}

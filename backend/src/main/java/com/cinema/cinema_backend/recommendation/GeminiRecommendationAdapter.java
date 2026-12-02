package com.cinema.cinema_backend.recommendation;

import com.cinema.cinema_backend.model.Favorite;
import com.cinema.cinema_backend.model.Movie;
import com.cinema.cinema_backend.repository.FavoriteRepository;
import com.cinema.cinema_backend.repository.MovieRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@Profile("!local-recommendations")
public class GeminiRecommendationAdapter implements RecommendationProvider {
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final FavoriteRepository favoriteRepository;
    private final MovieRepository movieRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;

    public GeminiRecommendationAdapter(
            FavoriteRepository favoriteRepository,
            MovieRepository movieRepository,
            @Value("${app.recommendations.gemini.api-key:${GEMINI_API_KEY:}}") String apiKey,
            @Value("${app.recommendations.gemini.model:${GEMINI_MODEL:gemini-3.5-flash-lite}}") String model
    ) {
        this.favoriteRepository = favoriteRepository;
        this.movieRepository = movieRepository;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<Movie> recommend(Long userId, int limit) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI recommendations are not configured. Set GEMINI_API_KEY on the backend."
            );
        }

        List<Favorite> favorites = favoriteRepository.findAllByUser_UserIdOrderByDateAddedDesc(userId);
        Map<String, Integer> favoriteGenreCounts = new HashMap<>();
        Set<String> favoriteMovieTitles = new LinkedHashSet<>();
        for (Favorite favorite : favorites) {
            Movie movie = favorite.getMovie();
            favoriteMovieTitles.add(normalizeTitle(movie.getTitle()));
            if (movie.getGenre() != null && !movie.getGenre().isBlank()) {
                favoriteGenreCounts.merge(movie.getGenre(), 1, Integer::sum);
            }
        }

        Map<String, Movie> uniqueCandidates = new HashMap<>();
        List<Movie> candidates = movieRepository.findAll().stream()
                .filter(movie -> !favoriteMovieTitles.contains(normalizeTitle(movie.getTitle())))
                .filter(movie -> uniqueCandidates.putIfAbsent(normalizeTitle(movie.getTitle()), movie) == null)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        try {
            String encodedModel = URLEncoder.encode(model, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(API_URL.formatted(encodedModel)))
                    .timeout(Duration.ofSeconds(30))
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(createRequest(favoriteGenreCounts, candidates, limit))
                    ))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        describeProviderError(response.statusCode(), response.body())
                );
            }
            return readRecommendations(response.body(), candidates, limit);
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The Gemini recommendation request was interrupted.",
                    exception
            );
        } catch (IOException | IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The Gemini recommendation provider could not be reached or returned an invalid response.",
                    exception
            );
        }
    }

    private String describeProviderError(int statusCode, String responseBody) {
        String message = "Gemini API returned HTTP " + statusCode + ".";
        try {
            String providerMessage = objectMapper.readTree(responseBody)
                    .path("error")
                    .path("message")
                    .asText("");
            if (!providerMessage.isBlank()) {
                String safeMessage = providerMessage
                        .replace(apiKey, "[redacted]")
                        .replaceAll("[\\r\\n\\t]+", " ")
                        .trim();
                if (safeMessage.length() > 300) {
                    safeMessage = safeMessage.substring(0, 300) + "...";
                }
                message += " " + safeMessage;
            }
        } catch (IOException ignored) {
            return message;
        }
        return message;
    }

    private Map<String, Object> createRequest(
            Map<String, Integer> favoriteGenreCounts,
            List<Movie> candidates,
            int limit
    ) {
        List<Map<String, Object>> movieSummaries = candidates.stream()
                .map(movie -> Map.<String, Object>of(
                        "id", movie.getMovieId(),
                        "title", movie.getTitle(),
                        "genre", movie.getGenre() == null ? "" : movie.getGenre(),
                        "status", movie.getStatus() == null ? "" : movie.getStatus()
                ))
                .toList();
        String systemMessage = """
                Recommend a small, personalized selection of movies for a cinema
                customer using only the supplied summarized favorite-genre counts
                and movie catalog. Return at most the requested number of distinct
                movie IDs; do not return the whole catalog. Favor genres matching
                the summary and include a variety of genres when possible. A movie
                status of COMING_SOON means it is not currently bookable. Do not
                invent IDs. No personal data or transaction history is provided.
                """;
        Map<String, Object> preferenceSummary = Map.of(
                "favoriteGenreCounts", favoriteGenreCounts,
                "candidateMovies", movieSummaries,
                "maximumRecommendations", limit
        );
        Map<String, Object> movieIdSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of("movieId", Map.of("type", "INTEGER")),
                "required", List.of("movieId"),
                "propertyOrdering", List.of("movieId")
        );
        Map<String, Object> responseSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "recommendations", Map.of(
                                "type", "ARRAY",
                                "items", movieIdSchema
                        )
                ),
                "required", List.of("recommendations"),
                "propertyOrdering", List.of("recommendations")
        );
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemMessage))),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of(
                                "text",
                                writeJson(preferenceSummary)
                        ))
                )),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", responseSchema
                )
        );
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not prepare anonymized recommendation preferences.",
                    exception
            );
        }
    }

    private List<Movie> readRecommendations(String responseBody, List<Movie> candidates, int limit)
            throws IOException {
        JsonNode response = objectMapper.readTree(responseBody);
        String resultJson = response.path("candidates").path(0)
                .path("content").path("parts").path(0).path("text").asText(null);
        if (resultJson == null || resultJson.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Gemini returned no recommendation data."
            );
        }

        JsonNode ids = objectMapper.readTree(resultJson).path("recommendations");
        Map<Long, Movie> candidatesById = new HashMap<>();
        candidates.forEach(movie -> candidatesById.put(movie.getMovieId(), movie));
        LinkedHashSet<Long> selectedIds = new LinkedHashSet<>();
        for (JsonNode item : ids) {
            if (item.path("movieId").canConvertToLong()) {
                long movieId = item.path("movieId").asLong();
                if (candidatesById.containsKey(movieId)) {
                    selectedIds.add(movieId);
                }
            }
        }
        List<Movie> recommendations = new ArrayList<>();
        selectedIds.stream().limit(Math.max(1, limit))
                .map(candidatesById::get)
                .forEach(recommendations::add);
        return List.copyOf(recommendations);
    }

    private String normalizeTitle(String title) {
        return title == null ? "" : title.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}

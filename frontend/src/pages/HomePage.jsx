import { useMovieContext } from '../context/MovieContext';
import MovieCarousel from '../components/MovieCarousel';
import MovieCard from '../components/MovieCard';
import { useEffect, useState } from 'react';
import { getRecommendations } from '../api/showtimeApi';

export default function HomePage() {
  const {
    movies,
    allMovies,
    loading,
    searchQuery,
    selectedGenre,
    showFavoritesOnly,
    favorites,
    clearFilters,
    currentUser
  } = useMovieContext();

  const isFiltering =
    (searchQuery && searchQuery.trim().length > 0) ||
    selectedGenre !== 'ALL' ||
    showFavoritesOnly;

  const [recommendationState, setRecommendationState] = useState({
    userId: null,
    movies: [],
    error: ''
  });
  useEffect(() => {
    if (!currentUser) return undefined;

    let ignore = false;
    getRecommendations(3)
      .then((result) => {
        if (!ignore) {
          setRecommendationState({ userId: currentUser.userId, movies: result, error: '' });
        }
      })
      .catch((error) => {
        if (!ignore) {
          setRecommendationState({
            userId: currentUser.userId,
            movies: [],
            error: error.message || 'AI recommendations are currently unavailable.'
          });
        }
      });

    return () => {
      ignore = true;
    };
  }, [currentUser]);
  const recommendationsReady = Boolean(currentUser)
    && recommendationState.userId === currentUser.userId;
  const recommendations = recommendationsReady ? recommendationState.movies : [];
  const recommendationError = recommendationsReady ? recommendationState.error : '';
  const recommendationsLoading = Boolean(currentUser) && !recommendationsReady;

  // Determine movies to display when filtering / favorites mode
  let displayMovies = movies;
  if (showFavoritesOnly) {
    displayMovies = allMovies.filter((m) => favorites.includes(m.movieId));
  }

  // Partition all movies for the standard carousels
  const currentlyRunningMovies = allMovies.filter(
    (m) => m.status === 'CURRENTLY_RUNNING'
  );
  const comingSoonMovies = allMovies.filter((m) => m.status === 'COMING_SOON');

  if (loading) {
    return (
      <div className="loading-state-container">
        <div className="spinner"></div>
        <p className="loading-text">Loading cinema schedule...</p>
      </div>
    );
  }

  return (
    <div className="ces-home-page">
      {/* Search / Filter Active State */}
      {isFiltering ? (
        <section className="search-results-section">
          <div className="results-header-bar">
            <div>
              <span className="results-badge">
                {showFavoritesOnly ? 'Saved Favorites' : 'Filtered Results'}
              </span>
              <h1 className="results-title">
                {showFavoritesOnly
                  ? 'Your Favorited Movies'
                  : searchQuery
                  ? `Search: "${searchQuery}"`
                  : `Genre: ${selectedGenre}`}
              </h1>
           
            </div>
            <button
              type="button"
              className="ces-btn btn-secondary"
              onClick={clearFilters}
            >
              ✕ Clear All Filters
            </button>
          </div>

          {/* If no movies match criteria */}
          {displayMovies.length === 0 ? (
            <div className="empty-results-card">
              <h2 className="empty-title">No Movies Found</h2>
              <p className="empty-desc">
                {showFavoritesOnly
                  ? "You haven't added any movies to your favorites yet. Select the heart on any movie to save it here."
                  : `We couldn't find any movies matching your search criteria. Please try a different title or reset your genre filters.`}
              </p>
              <button
                type="button"
                className="ces-btn btn-primary"
                onClick={clearFilters}
              >
                Reset & View All Movies
              </button>
            </div>
          ) : (
            <div className="results-grid">
              {displayMovies.map((movie) => (
                <MovieCard key={movie.movieId} movie={movie} />
              ))}
            </div>
          )}
        </section>
      ) : (
        /* Default Home View consisting only of Currently Showing and Coming Soon */
        <main className="carousels-container">
          {/* Currently Showing Carousel with Horizontal Scroll Arrows */}
          <MovieCarousel
            title="Currently Showing"
            subtitle="In Theaters Today"
            movies={currentlyRunningMovies}
          />

          {/* Coming Soon Carousel with Horizontal Scroll Arrows */}
          {currentUser && (
            <section className="search-results-section" aria-labelledby="recommendations-heading">
              <div className="results-header-bar">
                <div>
                  <span className="results-badge">AI powered</span>
                  <h1 className="results-title" id="recommendations-heading">Recommended Movies</h1>
                </div>
              </div>
              {recommendationsLoading && <p role="status">Finding movies you may like…</p>}
              {recommendationError && <p className="registration-error" role="alert">{recommendationError}</p>}
              {!recommendationsLoading && !recommendationError && recommendations.length === 0 && (
                <p>No recommendations are available right now.</p>
              )}
              {recommendations.length > 0 && (
                <div className="results-grid">
                  {recommendations.map((movie) => <MovieCard key={movie.movieId} movie={movie} />)}
                </div>
              )}
            </section>
          )}
          <MovieCarousel
            title="Coming Soon"
            subtitle="Upcoming Releases • Add to your favorites to receive alerts"
            movies={comingSoonMovies}
          />
        </main>
      )}
    </div>
  );
}

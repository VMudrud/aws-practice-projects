# Movie Watchlist — answer key (INSTRUCTOR ONLY)

Student repo: `C:\JavaProjects\aws-practice-projects\aws-practice-2-movie-watchlist` · package `com.practice.watchlist`
Paths below are relative to `src/main/java/com/practice/watchlist/`. Line numbers refer to the shipped (buggy) commit.

| # | Bug | Layer / kind | In ticket? | Visible test(s) failing | Hidden test(s) |
|---|-----|--------------|-----------|-------------------------|----------------|
| 1 | `existsByUserIdAndMovieId(movieId, userId)` — arguments swapped | Service → repository / logic | Yes (1) | `addToWatchlist_sameMovieTwice_returns409` | H1, H2 |
| 2 | `List<Integer>.remove(int)` removes by **index** | Java overload resolution | Yes (2) | `removeFromWatchlist_removesOnlyThatMovie` | H3 |
| 3 | Unknown user → 500 (`getReferenceById`) / 200 (no check in recommendations) | Spring Data / HTTP contract | No | `getWatchlist_unknownUser_returns404` | H4 |
| 4 | New `Rating` only added to the inverse `@OneToMany` without cascade → never saved | JPA | Yes (3) | `rateMovie_newRating_isVisibleOnTheMovie` | H7 |
| 5a | Favourite threshold `> 4` instead of `>= 4` | Logic | Yes (4) | `recommendations_includeUnratedMoviesFromFavouriteGenre` (two-bug test) | H8 |
| 5b | "Not rated yet" filter inverted | Logic | Yes (4) | same two-bug test | H8 |
| 6 | Missing `@Valid` on the rating body | Controller / Bean Validation | No | `rateMovie_withScoreAboveFive_returns400` | H5, H6 |

**Two-bug test:** `recommendations_includeUnratedMoviesFromFavouriteGenre` needs 5a **and** 5b (fix only the threshold →
returns `["Heat"]`; fix only the filter → still `[]`).
**Multi-file bugs:** 1 (`WatchlistService` ↔ `WatchlistRepository` parameter order), 3 (`WatchlistService` + `RecommendationService`
+ `GlobalExceptionHandler` generic 500), 4 (`MovieService` + `Movie` mapping + `Rating` owning side), 6 (`MovieController` + `RatingRequest`).
**Spring/JPA-specific, often misdiagnosed:** 4 (cascade/owning side), 3 (`getReferenceById` returns a lazy proxy).

Visible: 14 tests → 6 fail / 8 pass on the shipped code. Hidden: 10 tests → 2 pass / 8 fail on the shipped code.

## Red herrings (correct code, covered by passing tests)

- `Movie.averageScore()` uses `Math.round(average * 10) / 10.0` — looks like integer-division trouble, but `10.0` makes it
  a double division. Covered by `MovieTest.averageScore_isRoundedToOneDecimal`.
- `MovieRepository.findByGenreIgnoreCaseOrderByTitleAsc` + `genre.trim()` — looks like it could miss genres, but the README
  says the filter is case-insensitive. Covered by `listMovies_byGenre_returnsOnlyThatGenreSortedByTitle` (`?genre=crime`).
- Re-rating works (`rateMovie_againBySameUser_replacesTheScore` passes) because an *existing* rating is a managed entity —
  this is a useful contrast when the student investigates bug 4.

---

## Bug 1 — Duplicate add allowed (and false 409s)

- **Ticket:** "I can add the same movie again and again."
- **Visible:** `WatchlistApiTest.addToWatchlist_sameMovieTwice_returns409`.
- **Hidden:** H1 `addToWatchlist_movieNotYetInThisUsersList_returns201` (Carol adds movie 2: buggy code checks *user 2's*
  list for *movie 3* → true → false 409), H2 `addToWatchlist_duplicateOfStoredEntry_returns409WithBody`.
- **Root cause:** `service/WatchlistService.java:49` — `existsByUserIdAndMovieId(movie.getId(), user.getId())`. Both are
  `Integer`, so it compiles; the repository binds by `@Param` name, so the values land in the wrong slots.
- **Why AI misdiagnoses it:** assistants rewrite the JPQL (`count > 0`, `MEMBER OF`), suspect `@ElementCollection` or the
  transaction, or add a `contains()` check in Java (which "works" but leaves the false-positive call in place → H1 still fails).
- **Minimal fix:**
  ```diff
  -        if (watchlistRepository.existsByUserIdAndMovieId(movie.getId(), user.getId())) {
  +        if (watchlistRepository.existsByUserIdAndMovieId(user.getId(), movie.getId())) {
  ```
- **Hint ladder:** (1) "`POST /api/users/{id}/watchlist`, the duplicate check." → (2) "`WatchlistService.addMovie` and
  the repository method it calls." → (3) "Parameter order — when both arguments have the same type, the compiler can't help."
  → (4) student says: swap the arguments.

## Bug 2 — Removing one movie removes another / 500

- **Ticket:** "Removing a movie removes a different one — sometimes an error."
- **Visible:** `WatchlistApiTest.removeFromWatchlist_removesOnlyThatMovie` (list `[3, 6, 1]`, remove 1 → buggy removes index 1 → `[3, 1]`).
- **Hidden:** H3 `removeFromWatchlist_onlyItem_leavesEmptyWatchlist` (list `[9]`, remove 9 → `IndexOutOfBoundsException` → 500).
- **Root cause:** `service/WatchlistService.java:64` — `movieIds` is `List<Integer>`, `movieId` is a primitive `int`, so
  `remove(int index)` is chosen over `remove(Object)`. Note `contains(movieId)` two lines earlier works (autoboxing), which
  makes the bug confusing.
- **Why AI misdiagnoses it:** it blames `@OrderColumn`, the element-collection update, or a missing `save()`.
- **Minimal fix:**
  ```diff
  -        watchlist.getMovieIds().remove(movieId);
  +        watchlist.getMovieIds().remove(Integer.valueOf(movieId));
  ```
- **Hint ladder:** (1) "`DELETE …/watchlist/{movieId}`." → (2) "`WatchlistService.removeMovie` — the last line." →
  (3) "`List.remove` has two overloads; which one does an `int` pick?" → (4) student says: box it / `remove((Integer) movieId)`.

## Bug 3 — Unknown user → 500 (watchlist) / 200 (recommendations)

- **Ticket:** not reported.
- **Visible:** `WatchlistApiTest.getWatchlist_unknownUser_returns404`. **Hidden:** H4 `recommendations_unknownUser_returns404`.
- **Root cause:** `service/WatchlistService.java:37` uses `userRepository.getReferenceById(userId)`, which returns an
  uninitialised proxy; `user.getName()` in `toResponse` throws `EntityNotFoundException`, which only the generic handler
  catches → `500 INTERNAL_ERROR`. `service/RecommendationService.java:35` doesn't check the user at all → `200 []`.
  Every other path uses `findById(...).orElseThrow(NotFoundException::user)`.
- **Why AI misdiagnoses it:** it adds an `@ExceptionHandler(EntityNotFoundException.class)` returning 404 (fixes the visible
  test but leaves recommendations returning 200 → H4 fails, and the body may not match), or wraps it in try/catch.
- **Minimal fix:**
  ```diff
  --- service/WatchlistService.java
  -        User user = userRepository.getReferenceById(userId);
  +        User user = findUser(userId);
  --- service/RecommendationService.java  (inject UserRepository)
  +        if (!userRepository.existsById(userId)) {
  +            throw NotFoundException.user(userId);
  +        }
           List<Rating> ratings = ratingRepository.findByUserId(userId);
  ```
- **Hint ladder:** (1) "Unknown user in the path." → (2) "Compare how `getWatchlist` loads the user with `addMovie`." →
  (3) "`getReferenceById` vs `findById` — proxies and when they hit the database." → (4) student says: use `findUser`;
  then ask "are there other endpoints with `{userId}` in the README?"

## Bug 4 — New ratings are not persisted

- **Ticket:** "My ratings vanish after a refresh."
- **Visible:** `MovieApiTest.rateMovie_newRating_isVisibleOnTheMovie` (POST says `ratingCount 1`, GET says 0).
- **Hidden:** H7 `rateMovie_scoreFive_isPersistedAndAveraged`.
- **Root cause:** `service/MovieService.java:61` adds the new `Rating` to `movie.getRatings()`; `model/Movie.java:30` is
  `@OneToMany(mappedBy = "movie")` with no cascade, and nothing calls `ratingRepository.save`. The inverse side is not
  written by Hibernate, and the transient `Rating` is simply dropped at commit. The response is built from the in-memory
  collection, so it looks right.
- **Why AI misdiagnoses it:** "add `@Transactional`" (it's there), "call `movieRepository.save(movie)`" (doesn't cascade
  either), "make it `FetchType.EAGER`", or "the test is reading a cached value".
- **Minimal fix (either):**
  ```diff
  --- model/Movie.java
  -    @OneToMany(mappedBy = "movie")
  +    @OneToMany(mappedBy = "movie", cascade = CascadeType.ALL)
  ```
  or inject `RatingRepository` into `MovieService` and `ratingRepository.save(rating)` for new ratings.
- **Hint ladder:** (1) "Rate, then GET the movie." → (2) "`MovieService.rate` — which branch runs for a new rating, and what
  is different from the re-rate branch?" → (3) "JPA: owning side vs inverse side, cascade, managed vs transient entities." →
  (4) student says: cascade persist on `ratings` (or save the rating).

## Bug 5 — Recommendations always empty (two bugs)

- **Ticket:** "'Recommended for you' is always empty."
- **Visible:** `RecommendationApiTest.recommendations_includeUnratedMoviesFromFavouriteGenre` (Bob → Pulp Fiction, The Godfather).
- **Hidden:** H8 `recommendations_coverEveryFavouriteGenre` (Carol: a 4 and a 5 → Sci-Fi + Animation, rated ones excluded).
- **Root cause:** `service/RecommendationService.java:38` `r.getScore() > FAVOURITE_SCORE` (README: 4 or higher) and
  `:50` `.filter(movie -> ratedMovieIds.contains(...))` keeps exactly the movies the user already rated.
  Alice's 5-star rating hides 5a in manual testing.
- **Why AI misdiagnoses it:** it fixes one of the two and declares victory; or blames `findByGenreIn` with a `Set`.
- **Minimal fix:**
  ```diff
  -                .filter(r -> r.getScore() > FAVOURITE_SCORE)
  +                .filter(r -> r.getScore() >= FAVOURITE_SCORE)
  …
  -                .filter(movie -> ratedMovieIds.contains(movie.getId()))
  +                .filter(movie -> !ratedMovieIds.contains(movie.getId()))
  ```
- **Hint ladder:** (1) "Recommendations for Bob." → (2) "`RecommendationService.recommendFor` — print `favouriteGenres` and
  the list before sorting." → (3) "Boundary conditions; and read each filter as 'keep when…'." → (4) student states both changes.

## Bug 6 — Rating 0 / 6 / missing accepted

- **Ticket:** not reported.
- **Visible:** `MovieApiTest.rateMovie_withScoreAboveFive_returns400`. **Hidden:** H5 `rateMovie_scoreZero_returns400`,
  H6 `rateMovie_missingScore_returns400` (buggy code: NPE when unboxing → 500).
- **Root cause:** `controller/MovieController.java:38` — `@RequestBody RatingRequest request` without `@Valid`, so the
  `@Min/@Max/@NotNull` on `RatingRequest` never run. `UserController.addToWatchlist` has `@Valid` — useful comparison.
- **Why AI misdiagnoses it:** it adds manual `if (score < 1 || score > 5)` checks in the service (works for 0/6, but
  `null` still NPEs → H6 fails, and the error body differs), or changes `Integer` to `int`.
- **Minimal fix:**
  ```diff
  -    public RatingResponse rate(@PathVariable int movieId, @RequestBody RatingRequest request) {
  +    public RatingResponse rate(@PathVariable int movieId, @Valid @RequestBody RatingRequest request) {
  ```
- **Hint ladder:** (1) "Rating validation." → (2) "`RatingRequest` has constraints — who triggers them? Compare the two
  controllers." → (3) "Bean Validation on `@RequestBody` needs `@Valid`." → (4) student says: add `@Valid`.

---

## Hidden tests (`hidden-tests/com/practice/watchlist/hidden/WatchlistHiddenTest.java`)

| Id | Test | Bug(s) | Shipped code |
|----|------|--------|--------------|
| H1 | `addToWatchlist_movieNotYetInThisUsersList_returns201` | 1 (false positive) | FAIL |
| H2 | `addToWatchlist_duplicateOfStoredEntry_returns409WithBody` | 1 (body) | FAIL |
| H3 | `removeFromWatchlist_onlyItem_leavesEmptyWatchlist` | 2 | FAIL |
| H4 | `recommendations_unknownUser_returns404` | 3 (second call site) | FAIL |
| H5 | `rateMovie_scoreZero_returns400` | 6 (lower bound) | FAIL |
| H6 | `rateMovie_missingScore_returns400` | 6 (null) | FAIL |
| H7 | `rateMovie_scoreFive_isPersistedAndAveraged` | 4 (+ upper bound) | FAIL |
| H8 | `recommendations_coverEveryFavouriteGenre` | 5a + 5b | FAIL |
| H9 | `getWatchlist_userWithoutWatchlist_returnsEmptyItems` | protects (no over-eager 404) | pass |
| H10 | `rateMovie_unknownUser_returns404` | protects | pass |

---

## What a good AI transcript looks like (bug 4)

> **Student:** `rateMovie_newRating_isVisibleOnTheMovie`: the POST returns ratingCount 1, but the GET right after says 0.
> Where does the POST's number come from?
> **AI:** From `movie.getRatings().size()` in `MovieService.rate`, i.e. the in-memory collection. The GET reloads from the DB.
> **Student:** So it's not saved. But re-rating works — that test passes. Hypothesis: a *new* `Rating` is never persisted,
> an existing one is updated by dirty checking.
> **AI:** That matches the two branches. What does adding an object to `movie.getRatings()` do in JPA, given the mapping on
> `Movie.ratings`? (step 3: owning side / cascade)
> **Student:** `mappedBy` means `Rating.movie` owns the relationship, and there's no cascade, so nothing persists the new
> rating. I'll add `cascade = CascadeType.ALL` to `Movie.ratings`.
> **AI:** Done. All tests: the rating test is green, nothing else changed. README also says scores 1–5 — have you checked
> what happens at the boundaries?

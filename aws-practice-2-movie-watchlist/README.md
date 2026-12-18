# Movie Watchlist — watchlists, ratings and recommendations API

A small REST service behind a movie app. Users keep a **watchlist** of movies they want to see, **rate**
movies from 1 to 5, and get **recommendations** based on what they liked.

**This README is the API contract.** If the code and this document disagree, this document is right.

---

## Running

```bash
./mvnw spring-boot:run        # starts on http://localhost:8080 (Windows: mvnw.cmd spring-boot:run)
./mvnw test                   # runs the test suite
./mvnw test -Dtest=WatchlistApiTest#addToWatchlist_unknownMovie_returns404   # a single test
```

Java 21+ is required. The app uses an in-memory H2 database that is re-created and re-seeded on every start.
H2 console: <http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:mem:watchlist`, user `sa`, empty password.

Project layout: `controller` → `service` → `repository`, with JPA entities in `model`, request/response
records in `dto` and error handling in `exception`.

---

## Seed data

Loaded at start-up (`config/DataSeeder`).

**Users:** 1 Alice · 2 Bob · 3 Carol · 4 Dave

**Movies:**

| Id | Title         | Genre     | Year |
|----|---------------|-----------|------|
| 1  | Inception     | Sci-Fi    | 2010 |
| 2  | The Matrix    | Sci-Fi    | 1999 |
| 3  | Interstellar  | Sci-Fi    | 2014 |
| 4  | Heat          | Crime     | 1995 |
| 5  | The Godfather | Crime     | 1972 |
| 6  | Pulp Fiction  | Crime     | 1994 |
| 7  | Up            | Animation | 2009 |
| 8  | Toy Story     | Animation | 1995 |
| 9  | Arrival       | Sci-Fi    | 2016 |
| 10 | Spirited Away | Animation | 2001 |

**Ratings:**

| User      | Movie (score)                                      |
|-----------|----------------------------------------------------|
| Alice (1) | Inception 5, Up 3                                  |
| Bob (2)   | Heat 4, Up 2                                       |
| Carol (3) | The Matrix 4, Toy Story 5, The Godfather 1         |
| Dave (4)  | —                                                  |

**Watchlists** (in the order the movies were added):

| User      | Watchlist                  |
|-----------|----------------------------|
| Alice (1) | The Matrix, Interstellar   |
| Bob (2)   | Inception, Interstellar    |
| Carol (3) | — (none yet)               |
| Dave (4)  | — (none yet)               |

---

## Business rules

### Watchlist
- Every user has at most one watchlist. It is created automatically when they add their first movie.
  A user who never added anything has an **empty** watchlist (not a 404).
- A movie can be in a user's watchlist **only once**. Adding it again is rejected with `409 ALREADY_IN_WATCHLIST`.
  Whether *other* users have the movie in their watchlist doesn't matter.
- Items are returned in the order they were added (oldest first).
- Removing a movie removes **exactly that movie**; the order of the remaining items is kept.

### Ratings
- A score is an integer from **1 to 5** (inclusive).
- A user has at most one rating per movie. Rating a movie again **replaces** the previous score.
- A rating is stored permanently: after rating, `GET /api/movies/{id}` shows the new `ratingCount` / `averageScore`.
- `averageScore` is the mean of all scores, rounded to 1 decimal (`4.666… → 4.7`), or `null` when there are no ratings.

### Recommendations
- A user's **favourite genres** are the genres of every movie they rated **4 or higher**.
- Recommendations are all movies in the favourite genres that the user has **not rated yet**, sorted by title (A→Z).
- A user with no favourite genres gets an empty list.

---

## Error format

```json
{ "error": "ERROR_CODE", "message": "Human readable message" }
```

| Status | `error`                | `message`                                              |
|--------|------------------------|--------------------------------------------------------|
| 400    | `VALIDATION_ERROR`     | `<field>: <reason>` (first invalid field)              |
| 400    | `MALFORMED_REQUEST`    | `Request is missing or malformed` (bad JSON, non-numeric id) |
| 404    | `USER_NOT_FOUND`       | `User <id> not found`                                  |
| 404    | `MOVIE_NOT_FOUND`      | `Movie <id> not found`                                 |
| 404    | `NOT_IN_WATCHLIST`     | `Movie <movieId> is not in the watchlist of user <userId>` |
| 409    | `ALREADY_IN_WATCHLIST` | `Movie <movieId> is already in the watchlist of user <userId>` |

An unknown user or movie in the path is always a **404**, never a 500.

---

## Endpoints

### Movie object

```json
{ "id": 4, "title": "Heat", "genre": "Crime", "releaseYear": 1995, "averageScore": 4.0, "ratingCount": 1 }
```

### 1. `GET /api/movies?genre={genre}` — list movies

`genre` is optional and case-insensitive (`crime` matches `Crime`). Without it, all movies are returned.
`200 OK` — array of movie objects sorted by title.

### 2. `GET /api/movies/{movieId}` — get a movie

`200 OK` — movie object. Errors: `404 MOVIE_NOT_FOUND`.

### 3. `POST /api/movies/{movieId}/ratings` — rate a movie (create or replace)

Request:
```json
{ "userId": 2, "score": 4 }
```
- `userId` required
- `score` required, integer `1`–`5`

`200 OK`
```json
{ "movieId": 4, "userId": 2, "score": 4, "averageScore": 4.0, "ratingCount": 1 }
```
Errors: `400 VALIDATION_ERROR`, `400 MALFORMED_REQUEST`, `404 MOVIE_NOT_FOUND`, `404 USER_NOT_FOUND`.

### 4. `GET /api/users/{userId}/watchlist` — get a watchlist

`200 OK`
```json
{
  "userId": 1,
  "userName": "Alice",
  "items": [
    { "movieId": 2, "title": "The Matrix", "genre": "Sci-Fi" },
    { "movieId": 3, "title": "Interstellar", "genre": "Sci-Fi" }
  ]
}
```
Errors: `404 USER_NOT_FOUND`.

### 5. `POST /api/users/{userId}/watchlist` — add a movie

Request:
```json
{ "movieId": 7 }
```
`201 Created` — the whole updated watchlist (same shape as endpoint 4).
Errors: `400 VALIDATION_ERROR`, `404 USER_NOT_FOUND`, `404 MOVIE_NOT_FOUND`, `409 ALREADY_IN_WATCHLIST`.

### 6. `DELETE /api/users/{userId}/watchlist/{movieId}` — remove a movie

`204 No Content`.
Errors: `404 USER_NOT_FOUND`, `404 NOT_IN_WATCHLIST`.

### 7. `GET /api/users/{userId}/recommendations` — "Recommended for you"

`200 OK` — array of movie objects (see *Business rules → Recommendations*). Example for Bob (2):
`["Pulp Fiction", "The Godfather"]` (titles shown).
Errors: `404 USER_NOT_FOUND`.

---

## curl examples

```bash
curl localhost:8080/api/movies?genre=sci-fi
curl localhost:8080/api/users/1/watchlist
curl -X POST localhost:8080/api/users/4/watchlist -H 'Content-Type: application/json' -d '{"movieId":7}'
curl -X DELETE localhost:8080/api/users/1/watchlist/2
curl -X POST localhost:8080/api/movies/9/ratings -H 'Content-Type: application/json' -d '{"userId":4,"score":5}'
curl localhost:8080/api/users/2/recommendations
```

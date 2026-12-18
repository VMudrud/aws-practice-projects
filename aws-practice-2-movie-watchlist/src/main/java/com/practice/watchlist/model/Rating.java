package com.practice.watchlist.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * One user's score for one movie. A user has at most one rating per movie.
 */
@Entity
@Table(name = "ratings", uniqueConstraints = @UniqueConstraint(columnNames = {"movie_id", "user_id"}))
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "movie_id")
    private Movie movie;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    private int score;

    private Instant ratedAt;

    protected Rating() {
        // for JPA
    }

    public Rating(Movie movie, Integer userId, int score) {
        this.movie = movie;
        this.userId = userId;
        this.score = score;
        this.ratedAt = Instant.now();
    }

    public void changeScore(int score) {
        this.score = score;
        this.ratedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Movie getMovie() {
        return movie;
    }

    public Integer getUserId() {
        return userId;
    }

    public int getScore() {
        return score;
    }

    public Instant getRatedAt() {
        return ratedAt;
    }
}

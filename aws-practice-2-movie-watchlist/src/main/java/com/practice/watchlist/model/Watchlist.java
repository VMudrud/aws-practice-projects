package com.practice.watchlist.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * A user's watchlist: an ordered list of movie ids (oldest addition first).
 */
@Entity
@Table(name = "watchlists")
public class Watchlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private Integer userId;

    @ElementCollection
    @CollectionTable(name = "watchlist_movies", joinColumns = @JoinColumn(name = "watchlist_id"))
    @OrderColumn(name = "position")
    @Column(name = "movie_id")
    private List<Integer> movieIds = new ArrayList<>();

    protected Watchlist() {
        // for JPA
    }

    public Watchlist(Integer userId) {
        this.userId = userId;
    }

    public Watchlist(Integer userId, List<Integer> movieIds) {
        this.userId = userId;
        this.movieIds = new ArrayList<>(movieIds);
    }

    public Integer getId() {
        return id;
    }

    public Integer getUserId() {
        return userId;
    }

    public List<Integer> getMovieIds() {
        return movieIds;
    }
}

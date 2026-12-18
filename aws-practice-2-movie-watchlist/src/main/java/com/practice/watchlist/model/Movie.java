package com.practice.watchlist.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "movies")
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String genre;

    private int releaseYear;

    @OneToMany(mappedBy = "movie")
    private List<Rating> ratings = new ArrayList<>();

    protected Movie() {
        // for JPA
    }

    public Movie(String title, String genre, int releaseYear) {
        this.title = title;
        this.genre = genre;
        this.releaseYear = releaseYear;
    }

    /**
     * Average score rounded to one decimal place, or {@code null} if nobody has rated the movie yet.
     */
    public Double averageScore() {
        if (ratings.isEmpty()) {
            return null;
        }
        double average = ratings.stream().mapToInt(Rating::getScore).average().orElseThrow();
        return Math.round(average * 10) / 10.0;
    }

    public Integer getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getReleaseYear() {
        return releaseYear;
    }

    public List<Rating> getRatings() {
        return ratings;
    }
}

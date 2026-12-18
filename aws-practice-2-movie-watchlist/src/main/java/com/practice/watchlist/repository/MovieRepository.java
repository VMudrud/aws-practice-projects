package com.practice.watchlist.repository;

import com.practice.watchlist.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Integer> {

    List<Movie> findAllByOrderByTitleAsc();

    List<Movie> findByGenreIgnoreCaseOrderByTitleAsc(String genre);

    List<Movie> findByGenreIn(Collection<String> genres);
}

package com.practice.watchlist.repository;

import com.practice.watchlist.model.Watchlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<Watchlist, Integer> {

    Optional<Watchlist> findByUserId(Integer userId);

    @Query("""
            select case when count(w) > 0 then true else false end
            from Watchlist w join w.movieIds m
            where w.userId = :userId and m = :movieId
            """)
    boolean existsByUserIdAndMovieId(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
}

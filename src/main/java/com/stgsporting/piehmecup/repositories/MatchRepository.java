package com.stgsporting.piehmecup.repositories;

import com.stgsporting.piehmecup.entities.Match;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match,Long> {

    @Query("select count(m) > 0 from Match m " +
            "where (m.player1.id = :userId or m.player2.id = :userId) and m.endsAt > :now")
    boolean hasActiveMatch(@Param("userId") Long userId, @Param("now") Instant now);

    @Query("select m from Match m " +
            "where m.id = :matchId " +
            "and (m.player1.id = :userId or m.player2.id = :userId)")
    @EntityGraph(attributePaths = {"player1", "player2"})
    Optional<Match> findByIdAndParticipant(
            @Param("matchId") Long matchId,
            @Param("userId") Long userId
    );

    @EntityGraph(attributePaths = {"player1", "player2"})
    @Query("select m from Match m " +
            "where (m.player1.id = :userId or m.player2.id = :userId) and m.endsAt > :now " +
            "order by m.startsAt desc")
    List<Match> findActive(@Param("userId") Long userId, @Param("now") Instant now);

}

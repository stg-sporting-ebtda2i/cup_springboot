package com.stgsporting.piehmecup.repositories;

import com.stgsporting.piehmecup.entities.*;
import com.stgsporting.piehmecup.enums.MatchRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MatchRequestRepository extends JpaRepository<MatchRequest,Long> {

    @Query("SELECT count(r)>0 FROM MatchRequest r WHERE r.sender.id = :userId AND " +
            "r.status = :status AND r.expiresAt > :now")
    boolean hasActiveRequests(@Param("userId") Long userId, @Param("status") MatchRequestStatus status,
                              @Param("now") Instant now);

    @EntityGraph(attributePaths = {"sender", "receiver", "match", "match.player1", "match.player2"})
    Optional<MatchRequest> findWithDetailsById(Long id);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM MatchRequest r WHERE r.id = :id")
    Optional<MatchRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("select r from MatchRequest r join fetch r.sender " +
            "where r.receiver.id = :userId and r.status = :status and r.expiresAt > :now")
    List<MatchRequest> findIncoming(@Param("userId") Long userId, @Param("status") MatchRequestStatus status,
                                    @Param("now") Instant now);

    Optional<MatchRequest> findFirstBySenderIdAndStatusAndExpiresAtAfter(Long senderId, MatchRequestStatus status, Instant expiresAtAfter);
}

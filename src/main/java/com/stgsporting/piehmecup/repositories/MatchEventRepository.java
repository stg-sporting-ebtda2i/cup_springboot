package com.stgsporting.piehmecup.repositories;

import com.stgsporting.piehmecup.entities.MatchEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchEventRepository extends JpaRepository<MatchEvent, Long> {
    List<MatchEvent> findByMatchIdOrderBySequenceAsc(Long matchId);
}

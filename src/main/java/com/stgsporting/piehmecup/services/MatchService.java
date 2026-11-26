package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.dtos.matchmakings.ActiveMatchDTO;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchDTO;
import com.stgsporting.piehmecup.entities.Match;
import com.stgsporting.piehmecup.entities.MatchEvent;
import com.stgsporting.piehmecup.exceptions.MatchNotFoundException;
import com.stgsporting.piehmecup.repositories.MatchEventRepository;
import com.stgsporting.piehmecup.repositories.MatchRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MatchService {

    @Autowired
    private MatchRepository matchRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private MatchEventRepository matchEventRepository;

    public List<ActiveMatchDTO> getActiveMatches(Long userId, Instant now) {
        List<Match> matches = matchRepository.findActive(userId, now);
        return matches.stream().map(m -> ActiveMatchDTO.fromEntity(m, now)).toList();
    }

    @Transactional(readOnly = true)
    public MatchDTO findMatchById(Long matchId) {
        Match match = matchRepository.findByIdAndParticipant(matchId,
                userService.getAuthenticatableId()).orElseThrow(MatchNotFoundException::new);
        List<MatchEvent> events = matchEventRepository.findByMatchIdOrderBySequenceAsc(matchId);
        return MatchDTO.fromEntity(match, Instant.now(), events);
    }

}

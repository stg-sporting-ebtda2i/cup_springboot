package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchDTO;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchRequestDTO;
import com.stgsporting.piehmecup.engine.MatchSimulator;
import com.stgsporting.piehmecup.engine.Side;
import com.stgsporting.piehmecup.engine.SimulationResult;
import com.stgsporting.piehmecup.entities.Match;
import com.stgsporting.piehmecup.entities.MatchEvent;
import com.stgsporting.piehmecup.entities.MatchRequest;
import com.stgsporting.piehmecup.entities.User;
import com.stgsporting.piehmecup.enums.MatchRequestStatus;
import com.stgsporting.piehmecup.exceptions.*;
import com.stgsporting.piehmecup.repositories.MatchEventRepository;
import com.stgsporting.piehmecup.repositories.MatchRepository;
import com.stgsporting.piehmecup.repositories.MatchRequestRepository;
import com.stgsporting.piehmecup.repositories.UserRepository;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MatchRequestService {

    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private MatchRequestRepository matchRequestRepository;
    @Autowired
    private MatchRepository matchRepository;
    @Autowired
    private MatchEventRepository eventRepository;
    @Autowired
    private MatchSimulator simulator;
    @Autowired
    private SquadSnapshotFactory squadSnapshotFactory;

    @Transactional
    public MatchRequestDTO createMatchRequest(long opponentId) {
        long userId = userService.getAuthenticatableId();

        if (opponentId == userId)
            throw new ChallengingSameUser();

        List<User> users = userRepository.lockAllByIdOrderById(List.of(userId, opponentId));
        if (users.size() != 2) throw new UserNotFoundException();

        Instant now = Instant.now();

        if (matchRequestRepository.hasActiveRequests(userId, MatchRequestStatus.PENDING, now))
            throw new AlreadyHaveActiveMatchRequest();

        if (matchRepository.hasActiveMatch(userId, now))
            throw new AlreadyHaveActiveMatch();

        User user = userService.checkMatchesQuota(userId);
        User opponent = userService.checkMatchesQuota(opponentId);

        if (!user.haveQuotaToPlayMatch())
            throw new NotEnoughMatchQuota();

        if (!opponent.haveQuotaToPlayMatch())
            throw new NotEnoughMatchQuota("This player doesn't have enough quota to " +
                    "   play this match\nChallenge another one");

        if (!opponent.isActive())
            throw new ChallengingOfflineUser();

        if (matchRequestRepository.hasActiveRequests(opponentId, MatchRequestStatus.PENDING, now))
            throw new AlreadyHaveActiveMatchRequest("Opponent already have an active match request");

        if (matchRepository.hasActiveMatch(opponentId, now))
            throw new AlreadyHaveActiveMatch("Opponent already in a match");

        MatchRequest request = MatchRequest.builder()
                .sender(user)
                .receiver(opponent)
                .build();

        matchRequestRepository.save(request);
        return MatchRequestDTO.fromEntity(request, now, null);
    }

    public MatchRequestDTO getMatchRequest(Long matchRequestId) {
        MatchRequest request = matchRequestRepository.findWithDetailsById(matchRequestId)
                .orElseThrow(UnauthorizedAccessException::new);
        Long userId = userService.getAuthenticatableId();
        if (!request.getSender().getId().equals(userId) &&
                request.getReceiver() != null && !request.getReceiver().getId().equals(userId))
            throw new UnauthorizedAccessException();
        MatchRequestDTO dto = MatchRequestDTO.fromEntity(request, Instant.now(), null);
        if (dto.getMatch() != null) {
            dto.getMatch().setPlayer1Score(null);
            dto.getMatch().setPlayer2Score(null);
        }
        return dto;
    }

    @Transactional
    public void cancelMatchRequest(Long requestId) {
        long userId = userService.getAuthenticatableId();
        MatchRequest request = matchRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(UnauthorizedAccessException::new);
        Instant now = Instant.now();
        if (!request.getSender().getId().equals(userId))
            throw new UnauthorizedAccessException();
        if (!request.getEffectiveStatus(now).equals(MatchRequestStatus.PENDING))
            throw new RequestNotPendingException();
        request.setStatus(MatchRequestStatus.CANCELLED);
        request.setRespondedAt(now);
    }

    @Transactional
    public void declineMatchRequest(Long requestId) {
        long userId = userService.getAuthenticatableId();
        MatchRequest request = matchRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(UnauthorizedAccessException::new);
        Instant now = Instant.now();
        if (!request.getReceiver().getId().equals(userId))
            throw new UnauthorizedAccessException();
        if (!request.getEffectiveStatus(now).equals(MatchRequestStatus.PENDING))
            throw new RequestNotPendingException();
        request.setStatus(MatchRequestStatus.DECLINED);
        request.setRespondedAt(now);
    }

    @Transactional
    public MatchDTO acceptMatchRequest(Long requestId) {
        long userId = userService.getAuthenticatableId();
        MatchRequest request = matchRequestRepository.findWithDetailsByIdAndLock(requestId)
                .orElseThrow(RequestNotFoundException::new);
        Instant now = Instant.now();
        if (!request.getReceiver().getId().equals(userId))
            throw new UnauthorizedAccessException();
        if (request.getEffectiveStatus(now) != MatchRequestStatus.PENDING)
            throw new RequestNotPendingException();

        List<User> users = userRepository.lockAllByIdOrderById(
                List.of(request.getSender().getId(), request.getReceiver().getId()));
        for (User u : users) {
            if (u.getRemMatchesCount() > 0)
                u.setRemMatchesCount(u.getRemMatchesCount()-1);
            else {
                request.setStatus(MatchRequestStatus.EXPIRED);
                matchRequestRepository.save(request);
                throw new NotEnoughMatchQuota();
            }
        }

        SquadSnapshot player1Squad = squadSnapshotFactory.forUser(request.getSender());
        SquadSnapshot player2Squad = squadSnapshotFactory.forUser(request.getReceiver());

        long seed = ThreadLocalRandom.current().nextLong();
        SimulationResult result = simulator.simulate(player1Squad, player2Squad, seed);

        Match match = Match.builder()
                .player1(request.getSender())
                .player2(request.getReceiver())
                .player1Score(result.player1Score())
                .player2Score(result.player2Score())
                .durationSeconds(MatchmakingConfig.MATCH_DEFAULT_TIME_IN_SECONDS)
                .engineVersion(simulator.version())
                .player1Squad(player1Squad)
                .player2Squad(player2Squad)
                .seed(seed)
                .build();

        List<MatchEvent> events = result.events().stream().map(simulatedEvent -> {
            User user;
            if (simulatedEvent.side() == Side.PLAYER1) user = match.getPlayer1();
            else user = match.getPlayer2();
            return MatchEvent.builder()
                    .match(match)
                    .eventMinute(simulatedEvent.minute())
                    .sequence(simulatedEvent.sequence())
                    .eventType(simulatedEvent.type())
                    .user(user)
                    .playerId(simulatedEvent.playerId())
                    .eventData(simulatedEvent.data())
                    .build();
        }).toList();
        matchRepository.save(match);
        eventRepository.saveAll(events);
        userRepository.saveAll(users);

        request.setMatch(match);
        request.setStatus(MatchRequestStatus.ACCEPTED);
        request.setRespondedAt(now);

        return MatchDTO.fromEntity(match, now, events);
    }

    public List<MatchRequestDTO> getIncomingMatchRequests(Long userId, Instant now) {
        List<MatchRequest> requests = matchRequestRepository.findIncoming(userId,
                MatchRequestStatus.PENDING, now);
        return requests.stream().map((req) -> MatchRequestDTO.fromEntity(req, now, null)).toList();
    }

    public List<MatchRequestDTO> getOutgoingMatchRequests(Long userId, Instant now) {
        List<MatchRequest> requests = matchRequestRepository.findOutgoing(userId,
                MatchRequestStatus.PENDING, now);
        return requests.stream().map((req) -> MatchRequestDTO.fromEntity(req, now, null)).toList();
    }

}

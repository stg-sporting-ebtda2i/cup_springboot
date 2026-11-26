package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchDTO;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchRequestDTO;
import com.stgsporting.piehmecup.entities.Match;
import com.stgsporting.piehmecup.entities.MatchRequest;
import com.stgsporting.piehmecup.entities.User;
import com.stgsporting.piehmecup.enums.MatchRequestStatus;
import com.stgsporting.piehmecup.exceptions.*;
import com.stgsporting.piehmecup.repositories.MatchRepository;
import com.stgsporting.piehmecup.repositories.MatchRequestRepository;
import com.stgsporting.piehmecup.repositories.UserRepository;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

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
    private OwnedPlayersService ownedPlayersService;

    @Transactional
    public MatchRequestDTO createMatchRequest(long opponentId) {
        long userId = userService.getAuthenticatableId();

        if (opponentId == userId)
            throw new ChallengingSameUser();

        List<User> users = userRepository.lockAllByIdOrderById(List.of(userId, opponentId));
        if (users.size() != 2) throw new UserNotFoundException();
        User user = users.stream().filter(u -> u.getId().equals(userId)).findFirst().orElseThrow();
        User opponent = users.stream().filter(u -> u.getId().equals(opponentId)).findFirst().orElseThrow();

        Instant now = Instant.now();

        if (matchRequestRepository.hasActiveRequests(userId, MatchRequestStatus.PENDING, now))
            throw new AlreadyHaveActiveMatchRequest();

        if (matchRepository.hasActiveMatch(userId, now))
            throw new AlreadyHaveActiveMatch();

        user = userService.checkMatchesQuota();

        if (!user.haveQuotaToPlayMatch())
            throw new NotEnoughMatchQuota();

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
        return MatchRequestDTO.fromEntity(request, now);
    }

    public MatchRequestDTO getMatchRequest(Long matchRequestId) {
        MatchRequest request = matchRequestRepository.findWithDetailsById(matchRequestId)
                .orElseThrow(UnauthorizedAccessException::new);
        Long userId = userService.getAuthenticatableId();
        if (!request.getSender().getId().equals(userId) &&
                request.getReceiver() != null && !request.getReceiver().getId().equals(userId))
            throw new UnauthorizedAccessException();
        MatchRequestDTO dto = MatchRequestDTO.fromEntity(request, Instant.now());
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
        Match match = generateMatch(request);
        request.setMatch(match);
        request.setStatus(MatchRequestStatus.ACCEPTED);
        request.setRespondedAt(now);
        return MatchDTO.fromEntity(match, now);
    }

    public List<MatchRequestDTO> getIncomingMatchRequests(Long userId, Instant now) {
        List<MatchRequest> requests = matchRequestRepository.findIncoming(userId,
                MatchRequestStatus.PENDING, now);
        return requests.stream().map((req) -> MatchRequestDTO.fromEntity(req, now)).toList();
    }

    public List<MatchRequestDTO> getOutgoingMatchRequests(Long userId, Instant now) {
        List<MatchRequest> requests = matchRequestRepository.findOutgoing(userId,
                MatchRequestStatus.PENDING, now);
        return requests.stream().map((req) -> MatchRequestDTO.fromEntity(req, now)).toList();
    }

    private Match generateMatch(MatchRequest request) {
        Match match = Match.builder()
                .player1(request.getSender())
                .player2(request.getReceiver())
                .player1Score(10)
                .player2Score(1)
                .durationSeconds(MatchmakingConfig.MATCH_DEFAULT_TIME_IN_SECONDS)
                .engineVersion("1.0")
                .player1Squad(SquadSnapshot.fromLineup(ownedPlayersService.getLineup(request.getSender().getId())))
                .player2Squad(SquadSnapshot.fromLineup(ownedPlayersService.getLineup(request.getReceiver().getId())))
                .build();
        return match;
    }

}

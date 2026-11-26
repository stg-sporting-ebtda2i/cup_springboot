package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.dtos.matchmakings.MatchRequestDTO;
import com.stgsporting.piehmecup.entities.MatchRequest;
import com.stgsporting.piehmecup.entities.User;
import com.stgsporting.piehmecup.enums.MatchRequestStatus;
import com.stgsporting.piehmecup.exceptions.*;
import com.stgsporting.piehmecup.repositories.MatchRepository;
import com.stgsporting.piehmecup.repositories.MatchRequestRepository;
import com.stgsporting.piehmecup.repositories.UserRepository;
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

        MatchRequestDTO dto = new MatchRequestDTO();
        dto.setId(request.getId());
        dto.setCreatedAt(request.getCreatedAt());
        dto.setExpiresAt(request.getExpiresAt());
        dto.setSender(request.getSender().getUsername());
        dto.setReceiver(request.getReceiver().getUsername());
        dto.setStatus(request.getStatus().toString());
        return dto;
    }

    public List<MatchRequestDTO> getActiveMatchRequests() {
        throw new RuntimeException("Unimplemented yet");
    }

    public MatchRequestDTO getMatchRequest() {
        throw new RuntimeException("Unimplemented yet");
    }

    public void cancelMatchRequest() {
        throw new RuntimeException("Unimplemented yet");
    }

    public void acceptMatchRequest() {
        throw new RuntimeException("Unimplemented yet");
    }

    public void declineMatchRequest() {
        throw new RuntimeException("Unimplemented yet");
    }

}

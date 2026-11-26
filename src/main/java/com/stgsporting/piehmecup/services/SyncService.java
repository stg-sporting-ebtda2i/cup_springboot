package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.dtos.SyncDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class SyncService {

    @Autowired
    private UserService userService;
    @Autowired
    private MatchRequestService requestService;
    @Autowired
    private MatchService matchService;

    public SyncDTO sync() {
        Instant now = Instant.now();
        userService.updateLastSeen(now);
        Long userId = userService.getAuthenticatableId();
        return new SyncDTO(
                userService.getCoins(),
                requestService.getIncomingMatchRequests(userId, now),
                requestService.getOutgoingMatchRequests(userId, now),
                matchService.getActiveMatches(userId, now),
                now
        );
    }

}

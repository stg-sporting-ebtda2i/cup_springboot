package com.stgsporting.piehmecup.controllers;

import com.stgsporting.piehmecup.services.MatchRequestService;
import com.stgsporting.piehmecup.services.OwnedPlayersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/match-request")
public class MatchRequestsController {
    @Autowired
    private MatchRequestService matchRequestService;

    @PostMapping("/challenge/{opponentId}")
    public ResponseEntity<Object> createRequest(@PathVariable Long opponentId) {
        return ResponseEntity.ok().body(matchRequestService.createMatchRequest(opponentId));
    }

    @GetMapping("/refresh/{requestId}")
    public ResponseEntity<Object> getRequest(@PathVariable Long requestId) {
        return ResponseEntity.ok().body(matchRequestService.getMatchRequest(requestId));
    }

    @PostMapping("/cancel/{requestId}")
    public ResponseEntity<Object> cancelRequest(@PathVariable Long requestId) {
        matchRequestService.cancelMatchRequest(requestId);
        return ResponseEntity.ok().body(Map.of("message", "Request cancelled successfully"));
    }

    @PostMapping("/accept/{requestId}")
    public ResponseEntity<Object> acceptRequest(@PathVariable Long requestId) {
        return ResponseEntity.ok().body(matchRequestService.acceptMatchRequest(requestId));
    }

    @PostMapping("/decline/{requestId}")
    public ResponseEntity<Object> declineRequest(@PathVariable Long requestId) {
        matchRequestService.declineMatchRequest(requestId);
        return ResponseEntity.ok().body(Map.of("message", "Request declined successfully"));
    }

//    @GetMapping("/getLineup")
//    public ResponseEntity<Object> getLineup(){
//        return ResponseEntity.ok().body(ownedPlayersService.getLineup());
//    }
//
//    @GetMapping("/getLineup/{userId}")
//    public ResponseEntity<Object> getLineup(@PathVariable Long userId){
//        return ResponseEntity.ok().body(ownedPlayersService.getLineup(userId));
//    }
//
//    @PatchMapping("/buy/{playerId}")
//    public ResponseEntity<Object> addPlayerToUser(@PathVariable Long playerId){
//        ownedPlayersService.addPlayerToUser(playerId);
//        return ResponseEntity.ok().body("Player purchased successfully");
//    }
//
//    @PatchMapping("/sell/{playerId}")
//    public ResponseEntity<Object> removePlayerFromUser(@PathVariable Long playerId){
//        ownedPlayersService.removePlayerFromUser(playerId);
//        return ResponseEntity.ok().body("Player sold successfully");
//    }
}

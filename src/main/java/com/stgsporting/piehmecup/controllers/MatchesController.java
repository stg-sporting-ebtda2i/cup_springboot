package com.stgsporting.piehmecup.controllers;

import com.stgsporting.piehmecup.services.MatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/match")
public class MatchesController {

    @Autowired
    private MatchService matchService;

    @GetMapping("/{matchId}")
    public ResponseEntity<Object> findMatch(@PathVariable Long matchId) {
        return ResponseEntity.ok().body(matchService.findMatchById(matchId));
    }

}

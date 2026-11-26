package com.stgsporting.piehmecup.controllers;

import com.stgsporting.piehmecup.services.MatchRequestService;
import com.stgsporting.piehmecup.services.SyncService;
import com.stgsporting.piehmecup.services.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/sync")
public class SyncController {

    @Autowired
    private SyncService syncService;

    @GetMapping
    public ResponseEntity<Object> sync() {
        return ResponseEntity.ok().body(syncService.sync());
    }
}

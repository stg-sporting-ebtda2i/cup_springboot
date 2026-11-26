package com.stgsporting.piehmecup.dtos.matchmakings;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

@Getter
@Setter
@ToString
public class MatchRequestDTO {
    private Long id;
    private String sender;
    private String receiver;
    private String status;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant respondedAt;
    private MatchDTO match;
}

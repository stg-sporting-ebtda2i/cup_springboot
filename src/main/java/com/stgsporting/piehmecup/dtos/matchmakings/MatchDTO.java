package com.stgsporting.piehmecup.dtos.matchmakings;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@ToString
public class MatchDTO {
    private Long id;
    private String player1;
    private String player2;
    private String status;
    private Integer player1Score;
    private Integer player2Score;
    private Instant createdAt;
    private Instant startsAt;
    private Integer durationSeconds;
    private List<MatchEventDTO> events;
}

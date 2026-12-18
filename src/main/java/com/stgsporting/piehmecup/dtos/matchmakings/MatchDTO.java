package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.entities.Match;
import com.stgsporting.piehmecup.entities.MatchEvent;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ToString
public class MatchDTO {
    private Long id;
    private String player1;
    private String player2;
    private Long player1Id;
    private Long player2Id;
    private String status;
    private Integer player1Score;
    private Integer player2Score;
    private Instant createdAt;
    private Instant startsAt;
    private Integer durationSeconds;
    private List<MatchEventDTO> events;
    private SquadDTO player1Squad;
    private SquadDTO player2Squad;
    private Integer maxGameMinute;

    public static MatchDTO fromEntity(Match match, Instant now, List<MatchEvent> events) {
        MatchDTO dto = new MatchDTO();
        dto.setId(match.getId());
        dto.setPlayer1(match.getPlayer1().getUsername());
        dto.setPlayer2(match.getPlayer2().getUsername());
        dto.setPlayer1Id(match.getPlayer1().getId());
        dto.setPlayer2Id(match.getPlayer2().getId());
        dto.setStatus(match.getEffectiveStatus(now).name());
        dto.setPlayer1Score(match.getPlayer1Score());
        dto.setPlayer2Score(match.getPlayer2Score());
        dto.setCreatedAt(match.getCreatedAt());
        dto.setStartsAt(match.getStartsAt());
        dto.setDurationSeconds(match.getDurationSeconds());
        if (events == null)
            dto.setEvents(new ArrayList<>());
        else
            dto.setEvents(events.stream().map(MatchEventDTO::fromEntity).toList());
        dto.setPlayer1Squad(SquadDTO.from(match.getPlayer1().getId(), match.getPlayer1Squad()));
        dto.setPlayer2Squad(SquadDTO.from(match.getPlayer2().getId(), match.getPlayer2Squad()));
        dto.setMaxGameMinute(MatchmakingConfig.MATCH_MAX_GAME_MINUTE);
        return dto;
    }
}

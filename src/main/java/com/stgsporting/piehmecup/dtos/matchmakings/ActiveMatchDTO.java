package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.entities.Match;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@ToString
public class ActiveMatchDTO {
    private Long id;
    private String status;
    private Instant createdAt;
    private Instant startsAt;
    private Integer durationSeconds;
    private Integer maxGameMinute;

    public static ActiveMatchDTO fromEntity(Match match, Instant now) {
        ActiveMatchDTO dto = new ActiveMatchDTO();
        dto.setId(match.getId());
        dto.setStatus(match.getEffectiveStatus(now).name());
        dto.setCreatedAt(match.getCreatedAt());
        dto.setStartsAt(match.getStartsAt());
        dto.setDurationSeconds(match.getDurationSeconds());
        dto.setMaxGameMinute(MatchmakingConfig.MATCH_MAX_GAME_MINUTE);
        return dto;
    }
}

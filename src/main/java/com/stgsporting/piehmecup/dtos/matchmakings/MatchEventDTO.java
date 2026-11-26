package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.entities.MatchEvent;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class MatchEventDTO {
    private Long id;
    private Integer eventMinute;
    private Integer sequence;
    private String eventType;
    private Long userId;
    private Long playerId;
    private Map<String, Object> eventData;

    public static MatchEventDTO fromEntity(MatchEvent event) {
        MatchEventDTO dto = new MatchEventDTO();
        dto.setId(event.getId());
        dto.setEventMinute(event.getEventMinute());
        dto.setSequence(event.getSequence());
        dto.setEventType(event.getEventType().name());
        if (event.getUser() == null)
            dto.setUserId(null);
        else
            dto.setUserId(event.getUser().getId());
        if (event.getPlayerId() == null)
            dto.setPlayerId(null);
        else
            dto.setPlayerId(event.getPlayerId());
        dto.setEventData(event.getEventData());
        return dto;
    }
}

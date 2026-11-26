package com.stgsporting.piehmecup.dtos.matchmakings;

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
}

package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.entities.MatchEvent;
import com.stgsporting.piehmecup.entities.MatchRequest;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.List;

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

    public static MatchRequestDTO fromEntity(MatchRequest request, Instant now, List<MatchEvent> events) {
        MatchRequestDTO dto = new MatchRequestDTO();
        dto.setId(request.getId());
        dto.setSender(request.getSender().getUsername());
        dto.setReceiver(request.getReceiver().getUsername());
        dto.setCreatedAt(request.getCreatedAt());
        dto.setExpiresAt(request.getExpiresAt());
        dto.setStatus(request.getEffectiveStatus(now).name());
        dto.setRespondedAt(request.getRespondedAt());
        if (request.getMatch() == null)
            dto.setMatch(null);
        else
            dto.setMatch(MatchDTO.fromEntity(request.getMatch(), now, events));
        return dto;
    }
}

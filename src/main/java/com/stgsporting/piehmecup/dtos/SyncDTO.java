package com.stgsporting.piehmecup.dtos;
import com.stgsporting.piehmecup.dtos.matchmakings.ActiveMatchDTO;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchDTO;
import com.stgsporting.piehmecup.dtos.matchmakings.MatchRequestDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

public class SyncDTO {
    private Integer coins;
    private List<MatchRequestDTO> incomingRequests;
    private List<MatchRequestDTO> outgoingRequests;
    private List<ActiveMatchDTO> activeMatches;
    private Instant serverTime;
}

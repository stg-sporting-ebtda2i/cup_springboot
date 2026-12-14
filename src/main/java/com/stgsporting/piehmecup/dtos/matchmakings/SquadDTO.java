package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class SquadDTO {
    private Long userId;
    private List<SquadPlayerDTO> players;

    public static SquadDTO from(Long userId, SquadSnapshot squad) {
        return new SquadDTO(userId, squad.getPlayers().stream().map(SquadPlayerDTO::from).toList());
    }
}
package com.stgsporting.piehmecup.snapshots;

import com.stgsporting.piehmecup.dtos.players.PlayerDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SquadSnapshot {
    private List<PlayerSnapshot> players;

    public static SquadSnapshot fromLineup(List<PlayerDTO> players) {
        SquadSnapshot snapshot = new SquadSnapshot();
        snapshot.players = players.stream().map(PlayerSnapshot::fromDTO).toList();
        return snapshot;
    }
}
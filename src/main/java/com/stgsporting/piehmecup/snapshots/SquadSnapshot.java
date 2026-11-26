package com.stgsporting.piehmecup.snapshots;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SquadSnapshot {
    private List<PlayerSnapshot> players;
}
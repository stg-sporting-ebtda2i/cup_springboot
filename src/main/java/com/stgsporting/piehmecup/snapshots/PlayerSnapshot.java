package com.stgsporting.piehmecup.snapshots;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PlayerSnapshot {

    private Long playerId;
    private Integer rating;
    private String imgLink;
    private String name;
    private String nationality;
    private String club;
    private String league;
    private String position;

}

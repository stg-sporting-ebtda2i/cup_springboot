package com.stgsporting.piehmecup.dtos.matchmakings;

import com.stgsporting.piehmecup.snapshots.PlayerSnapshot;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SquadPlayerDTO {
    private Long playerId;
    private String name;
    private String imgLink;
    private String imgKey;
    private Integer rating;
    private String position;
    private String nationality;
    private String club;
    private String league;
    private Boolean userControlled;

    public static SquadPlayerDTO from(PlayerSnapshot p) {
        return new SquadPlayerDTO(p.getPlayerId(), p.getName(), p.getImgLink(), p.getImgKey(), p.getRating(),
                p.getPosition(), p.getNationality(), p.getClub(), p.getLeague(), p.isUserControlled());
    }
}

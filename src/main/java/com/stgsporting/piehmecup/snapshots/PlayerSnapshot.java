package com.stgsporting.piehmecup.snapshots;

import com.stgsporting.piehmecup.dtos.players.PlayerDTO;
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
    private String imgKey;
    private String name;
    private String nationality;
    private String club;
    private String league;
    private String position;

    public static PlayerSnapshot fromDTO(PlayerDTO dto) {
        PlayerSnapshot snapshot = new PlayerSnapshot();
        snapshot.playerId = dto.getId();
        snapshot.rating = dto.getRating();
        snapshot.imgLink = dto.getImageUrl();
        snapshot.imgKey = dto.getImageKey();
        snapshot.name = dto.getName();
        snapshot.nationality = dto.getNationality();
        snapshot.club = dto.getClub();
        snapshot.league = dto.getLeague();
        snapshot.position = dto.getPosition();
        return snapshot;
    }

}

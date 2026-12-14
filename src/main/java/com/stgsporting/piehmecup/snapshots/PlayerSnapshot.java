package com.stgsporting.piehmecup.snapshots;

import com.stgsporting.piehmecup.dtos.players.PlayerDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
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
    private boolean userControlled;

    public PlayerSnapshot(Long playerId, Integer rating, String imgLink, String name,
                          String nationality, String club, String league, String position) {
        this.playerId = playerId;
        this.rating = rating;
        this.imgLink = imgLink;
        this.name = name;
        this.nationality = nationality;
        this.club = club;
        this.league = league;
        this.position = position;
        this.userControlled = false;
    }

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

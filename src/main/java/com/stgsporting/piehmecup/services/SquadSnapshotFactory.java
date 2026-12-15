package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.entities.Position;
import com.stgsporting.piehmecup.entities.User;
import com.stgsporting.piehmecup.exceptions.UserPositionNotSelectedException;
import com.stgsporting.piehmecup.snapshots.PlayerSnapshot;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SquadSnapshotFactory {

    @Autowired
    private OwnedPlayersService ownedPlayersService;

    public SquadSnapshot forUser(User user) {
        Position position = user.getSelectedPosition();
        if (position == null)
            throw new UserPositionNotSelectedException();

        List<PlayerSnapshot> players = new ArrayList<>(
                SquadSnapshot.fromLineup(ownedPlayersService.getLineup(user.getId())).getPlayers());

        players.add(PlayerSnapshot.builder()
                .playerId(-user.getId())
                .rating(user.getCardRating())
                .position(position.getName())
                .userControlled(true)
                .name(user.getUsername())
                .club("Follow The Star")
                .league("Follow The Star")
                .nationality("Egypt")
                .build());
        return new SquadSnapshot(players);
    }
}

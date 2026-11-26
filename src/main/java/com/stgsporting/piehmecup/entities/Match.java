package com.stgsporting.piehmecup.entities;

import com.stgsporting.piehmecup.config.DatabaseEnum;
import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.enums.MatchStatus;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = DatabaseEnum.matchesTable,
        indexes = {
                @Index(name = "idx_match_player1_endsAt", columnList = DatabaseEnum.matchPlayer1Id+", "+
                        DatabaseEnum.matchEndsAt),
                @Index(name = "idx_match_player2_endsAt", columnList = DatabaseEnum.matchPlayer2Id+", "+
                DatabaseEnum.matchEndsAt)
        })
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = DatabaseEnum.matchPlayer1Id, nullable = false)
    private User player1;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = DatabaseEnum.matchPlayer2Id, nullable = false)
    private User player2;

    @Column(name = DatabaseEnum.matchPlayer1Score, nullable = false)
    private Integer player1Score;

    @Column(name = DatabaseEnum.matchPlayer2Score, nullable = false)
    private Integer player2Score;

    @Column(name = DatabaseEnum.matchCreatedAt, nullable = false)
    private Instant createdAt;

    @Column(name = DatabaseEnum.matchStartsAt, nullable = false)
    private Instant startsAt;

    @Column(name = DatabaseEnum.matchDurationSeconds, nullable = false)
    private Integer durationSeconds;

    @Column(name = DatabaseEnum.matchEndsAt, nullable = false)
    private Instant endsAt;

    @Column(name = DatabaseEnum.matchEngineVersion, nullable = false)
    private String engineVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = DatabaseEnum.matchPlayer1Squad, nullable = false, updatable = false)
    private SquadSnapshot player1Squad;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = DatabaseEnum.matchPlayer2Squad, nullable = false, updatable = false)
    private SquadSnapshot player2Squad;

    @Column(name = DatabaseEnum.matchSeed, nullable = false)
    private Long seed;

    @Builder
    private Match(User player1, User player2, Integer player1Score, Integer player2Score,
                  Instant createdAt, Instant startsAt, Integer durationSeconds,
                  String engineVersion, SquadSnapshot player1Squad, SquadSnapshot player2Squad, Long seed) {
        this.player1 = player1;
        this.player2 = player2;
        this.player1Score = player1Score;
        this.player2Score = player2Score;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.startsAt = startsAt == null ?
                this.createdAt.plusSeconds(MatchmakingConfig.MATCH_START_SECONDS_OFFSET) : startsAt;
        this.durationSeconds = durationSeconds == null ?
                MatchmakingConfig.MATCH_DEFAULT_TIME_IN_SECONDS : durationSeconds;
        this.endsAt = this.startsAt.plusSeconds(this.durationSeconds);
        this.engineVersion = engineVersion;
        this.player1Squad = player1Squad;
        this.player2Squad = player2Squad;
        this.seed = seed;
    }

    public MatchStatus getEffectiveStatus(Instant now) {
        if (now.isBefore(startsAt)) return MatchStatus.SCHEDULED;
        else if (now.isBefore(endsAt)) return MatchStatus.IN_PROGRESS;
        return MatchStatus.COMPLETED;
    }
}

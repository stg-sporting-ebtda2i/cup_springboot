package com.stgsporting.piehmecup.entities;

import com.stgsporting.piehmecup.config.DatabaseEnum;
import com.stgsporting.piehmecup.config.MatchmakingConfig;
import com.stgsporting.piehmecup.enums.MatchRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = DatabaseEnum.matchRequestsTable,
        indexes = {
                @Index(name = "idx_match_request_sender_status_expires", columnList =
                        DatabaseEnum.matchRequestSenderId+", "+DatabaseEnum.matchRequestStatus+", "+
                        DatabaseEnum.matchRequestExpiresAt),
                @Index(name = "idx_match_request_receiver_status_expires", columnList =
                        DatabaseEnum.matchRequestReceiverId+", "+DatabaseEnum.matchRequestStatus+", "+
                        DatabaseEnum.matchRequestExpiresAt),
        })
public class MatchRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = DatabaseEnum.matchRequestSenderId, nullable = false)
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = DatabaseEnum.matchRequestReceiverId, nullable = false)
    private User receiver;

    @Column(name = DatabaseEnum.matchRequestStatus, nullable = false)
    @Enumerated(EnumType.STRING)
    private MatchRequestStatus status;

    @Column(name = DatabaseEnum.matchRequestCreatedAt, nullable = false)
    private Instant createdAt;

    @Column(name = DatabaseEnum.matchRequestExpiresAt, nullable = false)
    private Instant expiresAt;

    @Column(name = DatabaseEnum.matchRequestRespondedAt)
    private Instant respondedAt;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = DatabaseEnum.matchRequestMatchId, unique = true)
    private Match match;

    @Builder
    private MatchRequest(User sender, User receiver, MatchRequestStatus status,
                         Instant createdAt, Instant respondedAt, Match match) {
        this.sender = sender;
        this.receiver = receiver;
        this.status = status == null ? MatchRequestStatus.PENDING : status;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.expiresAt = this.createdAt.plusSeconds(MatchmakingConfig.MATCH_REQUEST_EXPIRY_SECONDS);
        this.respondedAt = respondedAt;
        this.match = match;
    }

    public MatchRequestStatus getEffectiveStatus(Instant now) {
        if (status == MatchRequestStatus.PENDING && !expiresAt.isAfter(now))
            return MatchRequestStatus.EXPIRED;
        return status;
    }
}

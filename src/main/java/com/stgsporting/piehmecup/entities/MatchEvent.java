package com.stgsporting.piehmecup.entities;

import com.stgsporting.piehmecup.config.DatabaseEnum;
import com.stgsporting.piehmecup.enums.MatchEventType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Entity
@Builder
@Table(name = DatabaseEnum.matchEventsTable,
        uniqueConstraints = @UniqueConstraint(name = "uk_match_event_seq",
                columnNames = {DatabaseEnum.matchEventMatchId, DatabaseEnum.matchEventSequence}))
public class MatchEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = DatabaseEnum.matchEventMatchId, nullable = false)
    private Match match;

    @Column(name = DatabaseEnum.matchEventMinute, nullable = false)
    private Integer eventMinute;

    @Column(name = DatabaseEnum.matchEventSequence, nullable = false)
    private Integer sequence;

    @Enumerated(EnumType.STRING)
    @Column(name = DatabaseEnum.matchEventType, nullable = false)
    private MatchEventType eventType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = DatabaseEnum.matchEventUserId)
    private User user;

    @Column(name = DatabaseEnum.matchEventPlayerId)
    private Long playerId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = DatabaseEnum.matchEventData)
    private Map<String, Object> eventData;
}

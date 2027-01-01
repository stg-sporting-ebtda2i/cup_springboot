package com.stgsporting.piehmecup.dtos.insights;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserCoinsAuditDTO {
    private Long userId;
    private String username;
    private Long attendanceTableIncome;
    private Long attendanceTxIncome;
    private Long attendanceDiff;
    private Long quizIncome;
    private Long adminManualIncome;
    private Long adminFixesIncome;
    private Long totalIncome;
    private Long currentWalletCoins;
    private Long ownedPlayersValue;
    private Long ownedIconsValue;
    private Long ownedPositionsValue;
    private Long currentRatingValue;
    private Long totalAccounted;
    private Long difference;
}

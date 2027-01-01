package com.stgsporting.piehmecup.repositories;

import com.stgsporting.piehmecup.dtos.insights.BestSellerDTO;
import com.stgsporting.piehmecup.dtos.insights.UserLongMetricDTO;
import com.stgsporting.piehmecup.dtos.insights.UserSpendValueDTO;
import com.stgsporting.piehmecup.dtos.users.UserCoinsDTO;
import com.stgsporting.piehmecup.entities.Player;
import com.stgsporting.piehmecup.entities.SchoolYear;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InsightsRepository extends JpaRepository<Player, Long> {

    @Query("SELECT new com.stgsporting.piehmecup.dtos.insights.BestSellerDTO(COUNT(op), p.name) " +
            "FROM OwnedPlayer op JOIN op.player p " +
            "WHERE (:levelId IS NULL OR p.level.id = :levelId) " +
            "GROUP BY p.id, p.name " +
            "ORDER BY COUNT(op) DESC")
    List<BestSellerDTO> findBestSeller(@Param("levelId") Long levelId);

    @Query("SELECT COUNT(DISTINCT p.id) " +
            "FROM OwnedPlayer op JOIN op.player p " +
            "WHERE (:levelId IS NULL OR p.level.id = :levelId)")
    long countBestSeller(@Param("levelId") Long levelId);

    @Query("""
            SELECT new com.stgsporting.piehmecup.dtos.users.UserCoinsDTO(
                u,
                (
                    SELECT COALESCE(SUM(ct.amount), 0)
                    FROM TRANSACTIONS ct
                    WHERE ct.user = u AND ct.type = 'CREDIT' AND (
                        ct.description LIKE '%Admin%' OR
                        ct.description LIKE '%Attended%' OR
                        ct.description LIKE '%Question%' OR
                        ct.description LIKE '%Quiz%'
                    )
                ) - (
                    SELECT COALESCE(SUM(dt.amount), 0)
                    FROM TRANSACTIONS dt
                    WHERE dt.user = u AND dt.type = 'DEBIT' AND (
                        dt.description LIKE '%Admin%' OR
                        dt.description LIKE '%Quiz%' OR
                        dt.description LIKE '%deleted%'
                    )
                )
            )
            FROM User u
            LEFT JOIN u.totalChemistry tc
            WHERE u.schoolYear = :schoolYear
            ORDER BY
                (u.lineupRating.lineupRating + COALESCE(tc.totalChemistry, 0)) DESC,
                (
                    (
                        SELECT COALESCE(SUM(ct.amount), 0)
                        FROM TRANSACTIONS ct
                        WHERE ct.user = u AND ct.type = 'CREDIT' AND (
                            ct.description LIKE '%Admin%' OR
                            ct.description LIKE '%Attended%' OR
                            ct.description LIKE '%Question%' OR
                            ct.description LIKE '%Quiz%'
                        )
                    ) - (
                        SELECT COALESCE(SUM(dt.amount), 0)
                        FROM TRANSACTIONS dt
                        WHERE dt.user = u AND dt.type = 'DEBIT' AND (
                            dt.description LIKE '%Admin%' OR
                            dt.description LIKE '%Quiz%' OR
                            dt.description LIKE '%deleted%'
                        )
                    )
                ) DESC,
                u.id ASC
            """)
    List<UserCoinsDTO> findTopUsersByOverallScore(@Param("schoolYear") SchoolYear schoolYear, Pageable pageable);

    @Query("""
            SELECT new com.stgsporting.piehmecup.dtos.users.UserCoinsDTO(
                u,
                (
                    SELECT COALESCE(SUM(ct.amount), 0)
                    FROM TRANSACTIONS ct
                    WHERE ct.user = u AND ct.type = 'CREDIT' AND (
                        ct.description LIKE '%Admin%' OR
                        ct.description LIKE '%Attended%' OR
                        ct.description LIKE '%Question%' OR
                        ct.description LIKE '%Quiz%'
                    )
                ) - (
                    SELECT COALESCE(SUM(dt.amount), 0)
                    FROM TRANSACTIONS dt
                    WHERE dt.user = u AND dt.type = 'DEBIT' AND (
                        dt.description LIKE '%Admin%' OR
                        dt.description LIKE '%Quiz%' OR
                        dt.description LIKE '%deleted%'
                    )
                )
            )
            FROM User u
            WHERE u.id IN :userIds
            """)
    List<UserCoinsDTO> findUserCoinsByIds(@Param("userIds") List<Long> userIds);

    @Query("""
            SELECT new com.stgsporting.piehmecup.dtos.insights.UserSpendValueDTO(
                u,
                (
                    SELECT COALESCE(SUM(dt.amount), 0)
                    FROM TRANSACTIONS dt
                    WHERE dt.user = u
                    AND dt.type = 'DEBIT'
                    AND dt.description LIKE 'Player purchase:%'
                ) * 1.0,
                (
                    (
                        u.lineupRating.lineupRating + COALESCE(tc.totalChemistry, 0)
                    ) / NULLIF(
                        (
                            SELECT COALESCE(SUM(dt.amount), 0)
                            FROM TRANSACTIONS dt
                            WHERE dt.user = u
                            AND dt.type = 'DEBIT'
                            AND dt.description LIKE 'Player purchase:%'
                        ) * 1.0,
                        0.0
                    )
                ) * 1000.0
            )
            FROM User u
            LEFT JOIN u.totalChemistry tc
            WHERE u.schoolYear = :schoolYear
            AND (
                SELECT COALESCE(SUM(dt.amount), 0)
                FROM TRANSACTIONS dt
                WHERE dt.user = u
                AND dt.type = 'DEBIT'
                AND dt.description LIKE 'Player purchase:%'
            ) > 0
            ORDER BY (
                (
                    u.lineupRating.lineupRating + COALESCE(tc.totalChemistry, 0)
                ) / NULLIF(
                    (
                        SELECT COALESCE(SUM(dt.amount), 0)
                        FROM TRANSACTIONS dt
                        WHERE dt.user = u
                        AND dt.type = 'DEBIT'
                        AND dt.description LIKE 'Player purchase:%'
                    ) * 1.0,
                    0.0
                )
            ) DESC, u.id ASC
            """)
    List<UserSpendValueDTO> findTopUsersByValue(@Param("schoolYear") SchoolYear schoolYear, Pageable pageable);

    @Query("""
            SELECT COUNT(u)
            FROM User u
            WHERE u.schoolYear = :schoolYear
            AND (
                SELECT COALESCE(SUM(dt.amount), 0)
                FROM TRANSACTIONS dt
                WHERE dt.user = u
                AND dt.type = 'DEBIT'
                AND dt.description LIKE 'Player purchase:%'
            ) > 0
            """)
    long countTopUsersByValue(@Param("schoolYear") SchoolYear schoolYear);

    @Query("""
            SELECT new com.stgsporting.piehmecup.dtos.insights.UserLongMetricDTO(u, COUNT(a))
            FROM ATTENDANCE a
            JOIN a.user u
            WHERE u.schoolYear = :schoolYear
            AND a.approved = true
            GROUP BY u
            ORDER BY COUNT(a) DESC, u.id ASC
            """)
    List<UserLongMetricDTO> findTopUsersByApprovedAttendances(@Param("schoolYear") SchoolYear schoolYear, Pageable pageable);

    @Query("""
            SELECT COUNT(DISTINCT a.user.id)
            FROM ATTENDANCE a
            WHERE a.user.schoolYear = :schoolYear
            AND a.approved = true
            """)
    long countTopUsersByApprovedAttendances(@Param("schoolYear") SchoolYear schoolYear);

    @Query("""
            SELECT COUNT(a)
            FROM ATTENDANCE a
            WHERE a.user.schoolYear = :schoolYear
            AND a.approved = true
            """)
    Long countApprovedAttendancesBySchoolYear(@Param("schoolYear") SchoolYear schoolYear);

    @Query(nativeQuery = true, value = """
            SELECT
                u.id AS user_id,
                u.username,
                COALESCE(att_tbl.attendance_table_income, 0) AS attendance_table_income,
                COALESCE(tx_inc.attendance_tx_income, 0) AS attendance_tx_income,
                (COALESCE(att_tbl.attendance_table_income, 0) - COALESCE(tx_inc.attendance_tx_income, 0)) AS attendance_diff,
                COALESCE(tx_inc.quiz_income, 0) AS quiz_income,
                COALESCE(tx_inc.admin_manual_income, 0) AS admin_manual_income,
                COALESCE(tx_inc.admin_fixes_income, 0) AS admin_fixes_income,
                (
                    COALESCE(tx_inc.attendance_tx_income, 0)
                    + COALESCE(tx_inc.quiz_income, 0)
                    + COALESCE(tx_inc.admin_manual_income, 0)
                ) AS total_income,
                u.coins AS current_wallet_coins,
                COALESCE(op_val.players_value, 0) AS owned_players_value,
                COALESCE(oi_val.icons_value, 0) AS owned_icons_value,
                COALESCE(opos_val.positions_value, 0) AS owned_positions_value,
                ((u.card_rating - 50) * COALESCE(rp.rating_price, 0)) AS current_rating_value,
                (
                    u.coins
                    + COALESCE(op_val.players_value, 0)
                    + COALESCE(oi_val.icons_value, 0)
                    + COALESCE(opos_val.positions_value, 0)
                    + ((u.card_rating - 50) * COALESCE(rp.rating_price, 0))
                ) AS total_accounted,
                (
                    (
                        COALESCE(tx_inc.attendance_tx_income, 0)
                        + COALESCE(tx_inc.quiz_income, 0)
                        + COALESCE(tx_inc.admin_manual_income, 0)
                    )
                    - (
                        u.coins
                        + COALESCE(op_val.players_value, 0)
                        + COALESCE(oi_val.icons_value, 0)
                        + COALESCE(opos_val.positions_value, 0)
                        + ((u.card_rating - 50) * COALESCE(rp.rating_price, 0))
                    )
                ) AS difference
            FROM users u
            LEFT JOIN school_years sy ON sy.id = u.school_year_id
            LEFT JOIN (
                SELECT a.user_id, SUM(pr.coins) AS attendance_table_income
                FROM attendance a
                JOIN prices pr ON pr.id = a.price_id
                WHERE a.approved = 1
                GROUP BY a.user_id
            ) att_tbl ON att_tbl.user_id = u.id
            LEFT JOIN (
                SELECT
                    t.user_id,
                    SUM(CASE
                        WHEN t.type = 'CREDIT' AND t.description LIKE '%Attended%' THEN t.amount
                        WHEN t.type = 'DEBIT' AND t.description LIKE '%deleted%' AND t.description NOT LIKE '%Quiz%' THEN -t.amount
                        ELSE 0
                    END) AS attendance_tx_income,
                    SUM(CASE
                        WHEN t.type = 'CREDIT' AND (t.description LIKE '%Quiz%' OR t.description LIKE '%Question%') THEN t.amount
                        WHEN t.type = 'DEBIT' AND t.description LIKE '%Quiz%' THEN -t.amount
                        ELSE 0
                    END) AS quiz_income,
                    SUM(CASE
                        WHEN t.type = 'CREDIT' AND t.description LIKE '%Admin%' AND t.description NOT LIKE '%***%' THEN t.amount
                        WHEN t.type = 'DEBIT' AND t.description LIKE '%Admin%' AND t.description NOT LIKE '%***%' THEN -t.amount
                        ELSE 0
                    END) AS admin_manual_income,
                    SUM(CASE
                        WHEN t.type = 'CREDIT' AND t.description LIKE '%Admin%' AND t.description LIKE '%***%' THEN t.amount
                        WHEN t.type = 'DEBIT' AND t.description LIKE '%Admin%' AND t.description LIKE '%***%' THEN -t.amount
                        ELSE 0
                    END) AS admin_fixes_income
                FROM transactions t
                GROUP BY t.user_id
            ) tx_inc ON tx_inc.user_id = u.id
            LEFT JOIN (
                SELECT op.user_id, SUM(p.price) AS players_value
                FROM owned_players op
                JOIN players p ON p.id = op.player_id
                GROUP BY op.user_id
            ) op_val ON op_val.user_id = u.id
            LEFT JOIN (
                SELECT oi.user_id, SUM(i.price) AS icons_value
                FROM owned_icons oi
                JOIN icons i ON i.id = oi.icon_id
                GROUP BY oi.user_id
            ) oi_val ON oi_val.user_id = u.id
            LEFT JOIN (
                SELECT opos.user_id, SUM(pos.price) AS positions_value
                FROM owned_positions opos
                JOIN positions pos ON pos.id = opos.position_id
                WHERE pos.name <> 'GK'
                GROUP BY opos.user_id
            ) opos_val ON opos_val.user_id = u.id
            LEFT JOIN (
                SELECT level_id, MAX(coins) AS rating_price
                FROM prices
                WHERE name = 'Rating Price'
                GROUP BY level_id
            ) rp ON rp.level_id = sy.level_id
            WHERE (:levelId IS NULL OR sy.level_id = :levelId)
            HAVING difference <> 0
            ORDER BY difference DESC
            """)
    List<Object[]> findCoinsAudit(@Param("levelId") Long levelId);
}

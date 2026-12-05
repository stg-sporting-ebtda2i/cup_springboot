package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;
import com.stgsporting.piehmecup.snapshots.PlayerSnapshot;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import static com.stgsporting.piehmecup.engine.EngineTuning.*;

/**
 * Minute-by-minute simulation. All randomness comes from a single {@link Random} created
 * from the seed, so the same squads and seed always give the same match.
 *
 * Event conventions (side = which team the event is for):
 *   GOAL, SHOT_BLOCKED, SHOT_OFF_TARGET  attacking team, playerId = shooter
 *   SAVE                                 defending team,  playerId = goalkeeper, data.shooterId
 *   PENALTY_SCORED/SAVED/MISSED          attacking team,  playerId = taker, data.goalkeeperId
 *   YELLOW_CARD, SECOND_YELLOW_CARD, RED_CARD   the carded player's team
 */
@Component
public class DefaultMatchSimulator implements MatchSimulator {

    @Override
    public String version() {
        return ENGINE_VERSION;
    }

    @Override
    public SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad, long seed) {
        List<Member> members1 = toMembers(player1Squad, "Player 1");
        List<Member> members2 = toMembers(player2Squad, "Player 2");
        return new Run(new Random(seed), members1, members2).play();
    }

    // ---------------------------------------------------------------- validation

    private static List<Member> toMembers(SquadSnapshot squad, String label) {
        if (squad == null || squad.getPlayers() == null)
            throw new IllegalArgumentException(label + " squad is missing");
        List<PlayerSnapshot> players = squad.getPlayers();
        if (players.isEmpty())
            throw new IllegalArgumentException(label + " squad needs at least 1 player");

        List<Member> members = new ArrayList<>(players.size());
        Set<Long> ids = new HashSet<>();
        for (PlayerSnapshot p : players) {
            if (p == null || p.getPlayerId() == null || p.getRating() == null)
                throw new IllegalArgumentException(label + " squad has a player with a missing id or rating");
            if (!ids.add(p.getPlayerId()))
                throw new IllegalArgumentException(label + " squad has a duplicate player " + p.getPlayerId());
            members.add(new Member(p, Role.fromPosition(p.getPosition())));
        }
        return members;
    }

    // ---------------------------------------------------------------- model helpers

    private static double logistic(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }

    private static double logit(double p) {
        return Math.log(p / (1.0 - p));
    }

    /** Moves a base probability up or down by a rating difference, always staying inside (0, 1). */
    static double adjust(double base, double ratingDiff, double scale) {
        return logistic(logit(base) + ratingDiff / scale);
    }

    // ---------------------------------------------------------------- state

    private record Member(PlayerSnapshot player, Role role) {
        Long id() {
            return player.getPlayerId();
        }

        int rating() {
            return player.getRating();
        }
    }

    private static final class Team {
        final Side side;
        final List<Member> active;
        final Set<Long> yellowCarded = new HashSet<>();
        final double form;
        double keeper, defence, midfield, attack;

        Team(Side side, List<Member> members, double form) {
            this.side = side;
            this.active = new ArrayList<>(members);
            this.form = form;
            recompute();
        }

        /** Match form minus the penalty for every player short of a full squad (sent-off players count). */
        double adjustment() {
            int missing = Math.max(0, FULL_SQUAD_SIZE - active.size());
            return form - MISSING_PLAYER_PENALTY * missing;
        }

        void recompute() {
            double adj = adjustment();
            keeper = average(Role.GOALKEEPER) + adj;
            defence = average(Role.DEFENDER) + adj;
            midfield = average(Role.MIDFIELDER) + adj;
            attack = average(Role.ATTACKER) + adj;
        }

        private double average(Role role) {
            double sum = 0;
            int count = 0;
            for (Member m : active) {
                if (m.role() == role) {
                    sum += m.rating();
                    count++;
                }
            }
            return count == 0 ? FALLBACK_RATING : sum / count;
        }

        double buildUp() {
            return 0.5 * midfield + 0.5 * attack;
        }

        Member goalkeeper() {
            for (Member m : active)
                if (m.role() == Role.GOALKEEPER) return m;
            return null;
        }

        List<Member> outfield() {
            List<Member> list = new ArrayList<>(active.size());
            for (Member m : active)
                if (m.role() != Role.GOALKEEPER) list.add(m);
            return list;
        }
    }

    // ---------------------------------------------------------------- one match

    private static final class Run {
        private final Random rng;
        private final Team team1;
        private final Team team2;
        private final List<SimulatedEvent> events = new ArrayList<>();
        private int goals1;
        private int goals2;

        Run(Random rng, List<Member> members1, List<Member> members2) {
            this.rng = rng;
            // Fixed draw order (team 1 then team 2) keeps the stream reproducible.
            double form1 = drawForm();
            double form2 = drawForm();
            this.team1 = new Team(Side.PLAYER1, members1, form1);
            this.team2 = new Team(Side.PLAYER2, members2, form2);
        }

        private double drawForm() {
            double f = rng.nextGaussian() * FORM_SIGMA;
            return Math.max(-FORM_CAP, Math.min(FORM_CAP, f));
        }

        SimulationResult play() {
            for (int minute = 1; minute <= MATCH_MINUTES; minute++) {
                discipline(minute, team1);
                discipline(minute, team2);
                if (rng.nextDouble() < CHANCE_PROB_PER_MINUTE)
                    chance(minute);
            }
            return new SimulationResult(goals1, goals2, events);
        }

        private Team other(Team t) {
            return t == team1 ? team2 : team1;
        }

        // ------------------------------------------------------------ chances

        private void chance(int minute) {
            double edge = team1.buildUp() - team2.buildUp();
            Team attacker = rng.nextDouble() < logistic(edge / BUILD_UP_SCALE) ? team1 : team2;
            Team defender = other(attacker);

            if (rng.nextDouble() < PENALTY_PROB_PER_CHANCE) {
                penalty(minute, attacker, defender);
                return;
            }

            Member shooter = pickShooter(attacker);
            double shooterRating = shooter.rating() + attacker.adjustment();

            if (rng.nextDouble() < adjust(P_BLOCKED, defender.defence - attacker.attack, BLOCK_SCALE)) {
                add(minute, MatchEventType.SHOT_BLOCKED, attacker, shooter.id(), null);
                return;
            }
            if (rng.nextDouble() < adjust(P_OFF_TARGET, REFERENCE_RATING - shooterRating, OFF_TARGET_SCALE)) {
                add(minute, MatchEventType.SHOT_OFF_TARGET, attacker, shooter.id(), null);
                return;
            }
            if (rng.nextDouble() < adjust(P_GOAL_ON_TARGET, shooterRating - defender.keeper, GOAL_SCALE)) {
                goal(minute, attacker, shooter);
            } else {
                Member keeper = defender.goalkeeper();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put(EventDataKeys.SHOOTER_ID, shooter.id());
                add(minute, MatchEventType.SAVE, defender, keeper == null ? null : keeper.id(), data);
            }
        }

        private void goal(int minute, Team scorerTeam, Member scorer) {
            countGoal(scorerTeam);
            Map<String, Object> data = new LinkedHashMap<>();
            Member assist = rng.nextDouble() < ASSIST_PROB ? pickAssist(scorerTeam, scorer) : null;
            if (assist != null)
                data.put(EventDataKeys.ASSIST_PLAYER_ID, assist.id());
            data.put(EventDataKeys.SCORE, scoreMap());
            add(minute, MatchEventType.GOAL, scorerTeam, scorer.id(), data);
        }

        private void penalty(int minute, Team attacker, Team defender) {
            Member taker = bestOutfielder(attacker);
            double takerRating = taker.rating() + attacker.adjustment();
            Member keeper = defender.goalkeeper();

            Map<String, Object> data = new LinkedHashMap<>();
            if (keeper != null)
                data.put(EventDataKeys.GOALKEEPER_ID, keeper.id());

            if (rng.nextDouble() < adjust(P_PENALTY_SCORED, takerRating - defender.keeper, PENALTY_SCALE)) {
                countGoal(attacker);
                data.put(EventDataKeys.SCORE, scoreMap());
                add(minute, MatchEventType.PENALTY_SCORED, attacker, taker.id(), data);
            } else if (rng.nextDouble() < P_PENALTY_SAVED_GIVEN_MISS) {
                add(minute, MatchEventType.PENALTY_SAVED, attacker, taker.id(), data);
            } else {
                add(minute, MatchEventType.PENALTY_MISSED, attacker, taker.id(), data);
            }
        }

        private void countGoal(Team team) {
            if (team == team1) goals1++;
            else goals2++;
        }

        private Map<String, Object> scoreMap() {
            Map<String, Object> score = new LinkedHashMap<>();
            score.put(EventDataKeys.SCORE_P1, goals1);
            score.put(EventDataKeys.SCORE_P2, goals2);
            return score;
        }

        // ------------------------------------------------------------ discipline

        private void discipline(int minute, Team team) {
            double roll = rng.nextDouble();
            if (roll >= RED_PROB + YELLOW_PROB) return;
            if (team.active.size() <= MIN_ACTIVE_PLAYERS) return;

            Member victim = weightedPick(team.outfield(), m -> switch (m.role()) {
                case DEFENDER -> 3.0;
                case MIDFIELDER -> 2.0;
                default -> 1.0;
            });
            if (victim == null) return;

            if (roll < RED_PROB) {
                add(minute, MatchEventType.RED_CARD, team, victim.id(), null);
                sendOff(team, victim);
            } else if (team.yellowCarded.add(victim.id())) {
                add(minute, MatchEventType.YELLOW_CARD, team, victim.id(), null);
            } else {
                add(minute, MatchEventType.SECOND_YELLOW_CARD, team, victim.id(), null);
                sendOff(team, victim);
            }
        }

        private void sendOff(Team team, Member player) {
            team.active.remove(player);
            team.recompute();
        }

        // ------------------------------------------------------------ player selection

        private Member pickShooter(Team team) {
            List<Member> pool = team.outfield();
            if (pool.isEmpty()) pool = team.active;
            return weightedPick(pool, m -> {
                double roleWeight = switch (m.role()) {
                    case ATTACKER -> 6.0;
                    case MIDFIELDER -> 2.5;
                    case DEFENDER -> 0.7;
                    case GOALKEEPER -> 0.0;
                };
                return roleWeight * Math.exp((m.rating() - REFERENCE_RATING) / SHOOTER_RATING_SCALE);
            });
        }

        private Member pickAssist(Team team, Member scorer) {
            List<Member> pool = new ArrayList<>();
            for (Member m : team.outfield())
                if (!m.id().equals(scorer.id())) pool.add(m);
            return weightedPick(pool, m -> {
                double roleWeight = m.role() == Role.DEFENDER ? 1.0 : 3.0;
                return roleWeight * Math.exp((m.rating() - REFERENCE_RATING) / SHOOTER_RATING_SCALE);
            });
        }

        private Member bestOutfielder(Team team) {
            List<Member> pool = team.outfield();
            if (pool.isEmpty()) pool = team.active;
            Member best = pool.get(0);
            for (Member m : pool)
                if (m.rating() > best.rating()) best = m;
            return best;
        }

        /** Picks one member with probability proportional to its weight. Returns null for an empty pool. */
        private Member weightedPick(List<Member> pool, ToDoubleFunction<Member> weight) {
            if (pool.isEmpty()) return null;
            double[] w = new double[pool.size()];
            double total = 0;
            for (int i = 0; i < w.length; i++) {
                w[i] = Math.max(0.0, weight.applyAsDouble(pool.get(i)));
                total += w[i];
            }
            if (total <= 0) return pool.get(rng.nextInt(pool.size()));
            double roll = rng.nextDouble() * total;
            for (int i = 0; i < w.length; i++) {
                roll -= w[i];
                if (roll < 0) return pool.get(i);
            }
            return pool.get(pool.size() - 1);
        }

        // ------------------------------------------------------------ output

        private void add(int minute, MatchEventType type, Team team, Long playerId, Map<String, Object> data) {
            events.add(new SimulatedEvent(events.size() + 1, minute, type, team.side, playerId, data));
        }
    }
}

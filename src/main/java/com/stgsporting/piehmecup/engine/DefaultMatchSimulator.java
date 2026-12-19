package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;
import com.stgsporting.piehmecup.snapshots.PlayerSnapshot;
import com.stgsporting.piehmecup.snapshots.SquadSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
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
 * from the seed, so the same squads, seed and length always give the same match.
 *
 * Every match has the same frame: KICK_OFF (minute 0), HALF_TIME (half minute), FULL_TIME (last minute).
 * These have side = null; HALF_TIME and FULL_TIME carry the score. The events between them are placed
 * by EventScheduler: spread over each half, at most one per game minute, with the real time after
 * each event that EventPacing asks for.
 *
 * Event conventions (side = which team the event is for):
 *   GOAL, SHOT_BLOCKED, SHOT_OFF_TARGET, WOODWORK_HIT, GOAL_DISALLOWED, VAR_GOAL_*   attacking team, playerId = shooter
 *   OWN_GOAL                       the team of the player who scored it (the goal counts for the other team)
 *   SAVE                           defending team, playerId = goalkeeper, data.shooterId
 *   GOAL_KICK                      defending team, playerId = goalkeeper
 *   PENALTY_SCORED/SAVED/MISSED    attacking team, playerId = taker, data.goalkeeperId
 *   FOUL                           the team that committed it, playerId = offender, data.fouledPlayerId
 *   FREE_KICK, CORNER_KICK, THROW_IN, OFFSIDE   the team taking the kick / caught offside
 *   YELLOW_CARD, SECOND_YELLOW_CARD, RED_CARD, INJURY   the player's own team
 *   VAR_REVIEW                     the team the review is about (data.subject: GOAL, PENALTY or CARD).
 *                                  A review comes BEFORE its decision, so the score never goes down.
 */
@Component
public class DefaultMatchSimulator implements MatchSimulator {

    private static final String[] VAR_REASONS = {"OFFSIDE", "FOUL", "HANDBALL"};
    private static final long SCHEDULING_SALT = 0x5DEECE66DL;

    @Override
    public String version() {
        return ENGINE_VERSION;
    }

    @Override
    public SimulationResult simulate(SquadSnapshot player1Squad, SquadSnapshot player2Squad,
                                     long seed, MatchTiming timing) {
        if (timing == null)
            throw new IllegalArgumentException("Match timing is missing");
        List<Member> members1 = toMembers(player1Squad, "Player 1");
        List<Member> members2 = toMembers(player2Squad, "Player 2");
        // Scheduling has its own random stream, so it can never change what happens in the match.
        return new Run(new Random(seed), new Random(seed ^ SCHEDULING_SALT), timing, members1, members2).play();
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

    /** Weight by role only (goalkeepers get 0). */
    private static ToDoubleFunction<Member> byRole(double defender, double midfielder, double attacker) {
        return m -> switch (m.role()) {
            case DEFENDER -> defender;
            case MIDFIELDER -> midfielder;
            case ATTACKER -> attacker;
            case GOALKEEPER -> 0.0;
        };
    }

    /** Weight by role, boosted for better-rated players. */
    private static ToDoubleFunction<Member> byRoleAndRating(double defender, double midfielder, double attacker) {
        ToDoubleFunction<Member> role = byRole(defender, midfielder, attacker);
        return m -> role.applyAsDouble(m) * Math.exp((m.rating() - REFERENCE_RATING) / SHOOTER_RATING_SCALE);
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
        final Map<Long, EventScheduler.Draft> yellowDrafts = new HashMap<>();
        final double form;
        double keeper, defence, midfield, attack;

        Team(Side side, List<Member> members, double form) {
            this.side = side;
            this.active = new ArrayList<>(members);
            this.form = form;
            recompute();
        }

        /** Match form minus the penalty for every player short of a full squad (players who left count). */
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

        /** Outfield players, or everyone when only goalkeepers are left. */
        List<Member> outfieldOrAll() {
            List<Member> list = outfield();
            return list.isEmpty() ? new ArrayList<>(active) : list;
        }
    }

    // ---------------------------------------------------------------- one match

    private static final class Run {
        private final Random rng;
        private final Random schedulingRng;
        private final MatchTiming timing;
        private final int maxMinute;
        private final int halfMinute;
        private final Team team1;
        private final Team team2;
        private final List<EventScheduler.Draft> firstHalf = new ArrayList<>();
        private final List<EventScheduler.Draft> secondHalf = new ArrayList<>();
        private List<EventScheduler.Draft> current = firstHalf;
        private int goals1;
        private int goals2;

        Run(Random rng, Random schedulingRng, MatchTiming timing, List<Member> members1, List<Member> members2) {
            this.rng = rng;
            this.schedulingRng = schedulingRng;
            this.timing = timing;
            this.maxMinute = timing.maxGameMinute();
            this.halfMinute = timing.halfMinute();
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
            // 1. Play the match out. Minutes here are only the simulation's own clock.
            current = firstHalf;
            for (int minute = 1; minute <= halfMinute; minute++)
                playMinute(minute);
            Map<String, Object> halfTimeData = scoreData();
            current = secondHalf;
            for (int minute = halfMinute + 1; minute <= maxMinute; minute++)
                playMinute(minute);
            Map<String, Object> fullTimeData = scoreData();

            // 2. Put the events on the timeline: spread out, with enough real time after each one.
            double spm = timing.secondsPerMinute();
            int afterKickOff = EventPacing.gapMinutes(MatchEventType.KICK_OFF, spm);
            int afterHalfTime = EventPacing.gapMinutes(MatchEventType.HALF_TIME, spm);
            List<EventScheduler.Placed> first = EventScheduler.place(
                    firstHalf, afterKickOff, halfMinute, 1, halfMinute, spm, schedulingRng);
            List<EventScheduler.Placed> second = EventScheduler.place(
                    secondHalf, halfMinute + afterHalfTime, maxMinute, halfMinute + 1, maxMinute, spm, schedulingRng);

            // 3. Number them. There is no SECOND_HALF_START: HALF_TIME alone marks the break.
            List<SimulatedEvent> events = new ArrayList<>();
            events.add(numbered(events, 0, MatchEventType.KICK_OFF, null, null));
            for (EventScheduler.Placed p : first) events.add(numbered(events, p));
            events.add(numbered(events, halfMinute, MatchEventType.HALF_TIME, null, halfTimeData));
            for (EventScheduler.Placed p : second) events.add(numbered(events, p));
            events.add(numbered(events, maxMinute, MatchEventType.FULL_TIME, null, fullTimeData));
            return new SimulationResult(goals1, goals2, maxMinute, events);
        }

        private static SimulatedEvent numbered(List<SimulatedEvent> soFar, EventScheduler.Placed p) {
            EventScheduler.Draft d = p.draft();
            return new SimulatedEvent(soFar.size() + 1, p.minute(), d.type(), d.side(), d.playerId(), d.data());
        }

        /** Lifecycle events belong to neither team. */
        private static SimulatedEvent numbered(List<SimulatedEvent> soFar, int minute, MatchEventType type,
                                               Long playerId, Map<String, Object> data) {
            return new SimulatedEvent(soFar.size() + 1, minute, type, null, playerId, data);
        }

        private void playMinute(int minute) {
            foulPhase(minute, team1);
            foulPhase(minute, team2);
            offside(minute, team1);
            offside(minute, team2);
            throwIn(minute, team1);
            throwIn(minute, team2);
            injury(minute, team1);
            injury(minute, team2);
            if (rng.nextDouble() < CHANCE_PROB_PER_MINUTE)
                chance(minute);
        }

        private Team other(Team t) {
            return t == team1 ? team2 : team1;
        }

        // ------------------------------------------------------------ chances

        private void chance(int minute) {
            double edge = team1.buildUp() - team2.buildUp();
            Team attacker = rng.nextDouble() < logistic(edge / BUILD_UP_SCALE) ? team1 : team2;
            Team defender = other(attacker);

            if (rng.nextDouble() < special(PENALTY_PROB_PER_CHANCE)) {
                penalty(minute, attacker, defender);
                return;
            }
            shot(minute, attacker, defender, pickShooter(attacker), true);
        }

        /** Resolves one shot: blocked, off target (maybe the woodwork) or on target (goal or save). */
        private void shot(int minute, Team attacker, Team defender, Member shooter, boolean allowCorner) {
            double shooterRating = shooter.rating() + attacker.adjustment();

            if (rng.nextDouble() < adjust(P_BLOCKED, defender.defence - attacker.attack, BLOCK_SCALE)) {
                add(minute, MatchEventType.SHOT_BLOCKED, attacker, shooter.id(), null);
                if (allowCorner && rng.nextDouble() < P_CORNER_AFTER_BLOCK)
                    corner(minute, attacker, defender);
                return;
            }
            if (rng.nextDouble() < adjust(P_OFF_TARGET, REFERENCE_RATING - shooterRating, OFF_TARGET_SCALE)) {
                if (rng.nextDouble() < P_WOODWORK_GIVEN_OFF_TARGET) {
                    add(minute, MatchEventType.WOODWORK_HIT, attacker, shooter.id(), null);
                } else {
                    add(minute, MatchEventType.SHOT_OFF_TARGET, attacker, shooter.id(), null);
                    if (rng.nextDouble() < P_GOAL_KICK_AFTER_OFF_TARGET)
                        goalKick(minute, defender);
                }
                return;
            }
            if (rng.nextDouble() < adjust(P_GOAL_ON_TARGET, shooterRating - defender.keeper, GOAL_SCALE)) {
                goalAttempt(minute, attacker, defender, shooter);
            } else {
                Member keeper = defender.goalkeeper();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put(EventDataKeys.SHOOTER_ID, shooter.id());
                add(minute, MatchEventType.SAVE, defender, keeper == null ? null : keeper.id(), data);
                if (allowCorner && rng.nextDouble() < P_CORNER_AFTER_SAVE)
                    corner(minute, attacker, defender);
            }
        }

        /** The ball beat the goalkeeper: it may still be chalked off, checked by VAR, or turn into an own goal. */
        private void goalAttempt(int minute, Team attacker, Team defender, Member shooter) {
            double roll = rng.nextDouble();
            if (roll < special(P_OFFSIDE_DISALLOWED)) {
                add(minute, MatchEventType.GOAL_DISALLOWED, attacker, shooter.id(), data(EventDataKeys.REASON, "OFFSIDE"));
                if (rng.nextDouble() < P_VAR_OVERTURN_OFFSIDE) {
                    add(minute, MatchEventType.VAR_REVIEW, attacker, shooter.id(), data(EventDataKeys.SUBJECT, "GOAL"));
                    add(minute, MatchEventType.VAR_GOAL_AWARDED, attacker, shooter.id(), null);
                    scoreGoal(minute, attacker, defender, shooter, true);
                }
                return;
            }
            if (roll < special(P_OFFSIDE_DISALLOWED) + special(P_VAR_GOAL_CHECK)) {
                add(minute, MatchEventType.VAR_REVIEW, attacker, shooter.id(), data(EventDataKeys.SUBJECT, "GOAL"));
                if (rng.nextDouble() < P_VAR_GOAL_DISALLOWED) {
                    String reason = VAR_REASONS[rng.nextInt(VAR_REASONS.length)];
                    add(minute, MatchEventType.VAR_GOAL_DISALLOWED, attacker, shooter.id(), data(EventDataKeys.REASON, reason));
                    return;
                }
                scoreGoal(minute, attacker, defender, shooter, true);
                return;
            }
            scoreGoal(minute, attacker, defender, shooter, false);
        }

        private void scoreGoal(int minute, Team attacker, Team defender, Member shooter, boolean varChecked) {
            if (rng.nextDouble() < special(P_OWN_GOAL)) {
                Member unlucky = weightedPick(defender.outfield(), byRole(4.0, 1.5, 0.3));
                if (unlucky != null) {
                    countGoal(attacker);
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put(EventDataKeys.SHOOTER_ID, shooter.id());
                    data.put(EventDataKeys.SCORE, scoreMap());
                    add(minute, MatchEventType.OWN_GOAL, defender, unlucky.id(), data);
                    return;
                }
            }
            countGoal(attacker);
            Map<String, Object> data = new LinkedHashMap<>();
            Member assist = rng.nextDouble() < ASSIST_PROB ? pickAssist(attacker, shooter) : null;
            if (assist != null)
                data.put(EventDataKeys.ASSIST_PLAYER_ID, assist.id());
            if (varChecked)
                data.put(EventDataKeys.VAR_CHECKED, true);
            data.put(EventDataKeys.SCORE, scoreMap());
            add(minute, MatchEventType.GOAL, attacker, shooter.id(), data);
        }

        private void penalty(int minute, Team attacker, Team defender) {
            // The foul that gives the penalty, and what the referee does about it.
            Member offender = weightedPick(defender.outfieldOrAll(), byRole(4.0, 2.0, 0.5));
            Member victim = weightedPick(attacker.outfield(), byRole(1.0, 2.0, 3.0));
            Map<String, Object> foulData = new LinkedHashMap<>();
            if (victim != null)
                foulData.put(EventDataKeys.FOULED_PLAYER_ID, victim.id());
            foulData.put(EventDataKeys.IN_BOX, true);
            add(minute, MatchEventType.FOUL, defender, offender.id(), foulData);
            card(minute, defender, offender, P_YELLOW_BOX_FOUL, special(P_RED_BOX_FOUL));

            if (rng.nextDouble() < special(P_VAR_PENALTY_CHECK)) {
                add(minute, MatchEventType.VAR_REVIEW, attacker, victim == null ? null : victim.id(),
                        data(EventDataKeys.SUBJECT, "PENALTY"));
                if (rng.nextDouble() < P_VAR_PENALTY_CANCELLED) {
                    add(minute, MatchEventType.VAR_PENALTY_CANCELLED, attacker, null, null);
                    return;
                }
                add(minute, MatchEventType.VAR_PENALTY_AWARDED, attacker, null, null);
            }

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

        private void countGoal(Team scoringTeam) {
            if (scoringTeam == team1) goals1++;
            else goals2++;
        }

        private Map<String, Object> scoreMap() {
            Map<String, Object> score = new LinkedHashMap<>();
            score.put(EventDataKeys.SCORE_P1, goals1);
            score.put(EventDataKeys.SCORE_P2, goals2);
            return score;
        }

        private Map<String, Object> scoreData() {
            return data(EventDataKeys.SCORE, scoreMap());
        }

        // ------------------------------------------------------------ set pieces and flow of play

        private void corner(int minute, Team attacker, Team defender) {
            Member taker = weightedPick(attacker.outfieldOrAll(), byRoleAndRating(1.0, 3.0, 1.5));
            add(minute, MatchEventType.CORNER_KICK, attacker, taker.id(), null);
            if (rng.nextDouble() < P_CORNER_SHOT)
                shot(minute, attacker, defender, pickShooter(attacker), false);
        }

        private void goalKick(int minute, Team defender) {
            Member keeper = defender.goalkeeper();
            add(minute, MatchEventType.GOAL_KICK, defender, keeper == null ? null : keeper.id(), null);
        }

        private void freeKick(int minute, Team attacker) {
            Member taker = weightedPick(attacker.outfieldOrAll(), byRoleAndRating(0.8, 3.0, 2.5));
            add(minute, MatchEventType.FREE_KICK, attacker, taker.id(), null);
            if (rng.nextDouble() < P_FREE_KICK_SHOT)
                shot(minute, attacker, other(attacker), taker, true);
        }

        private void offside(int minute, Team team) {
            if (rng.nextDouble() >= P_OFFSIDE_PER_TEAM_MINUTE) return;
            Member player = weightedPick(team.outfield(), byRole(0.1, 1.0, 6.0));
            if (player != null)
                add(minute, MatchEventType.OFFSIDE, team, player.id(), null);
        }

        private void throwIn(int minute, Team team) {
            if (rng.nextDouble() >= P_THROW_IN_PER_TEAM_MINUTE) return;
            Member player = weightedPick(team.outfield(), byRole(3.0, 2.0, 1.0));
            if (player != null)
                add(minute, MatchEventType.THROW_IN, team, player.id(), null);
        }

        // ------------------------------------------------------------ fouls, cards, injuries

        private void foulPhase(int minute, Team committing) {
            if (rng.nextDouble() >= P_FOUL_PER_TEAM_MINUTE) return;
            Member offender = weightedPick(committing.outfield(), byRole(3.0, 2.0, 1.0));
            if (offender == null) return;
            Team fouled = other(committing);
            Member victim = weightedPick(fouled.outfield(), byRole(1.0, 2.0, 3.0));

            Map<String, Object> data = new LinkedHashMap<>();
            if (victim != null)
                data.put(EventDataKeys.FOULED_PLAYER_ID, victim.id());
            add(minute, MatchEventType.FOUL, committing, offender.id(), data);

            card(minute, committing, offender, P_YELLOW_GIVEN_FOUL, special(P_RED_GIVEN_FOUL));
            if (rng.nextDouble() < P_FREE_KICK_AFTER_FOUL)
                freeKick(minute, fouled);
        }

        /** Decides whether a foul is punished: nothing, a yellow, a second yellow, or a straight red. */
        private void card(int minute, Team team, Member player, double pYellow, double pRed) {
            double roll = rng.nextDouble();
            if (roll >= pRed + pYellow) return;
            if (player.role() == Role.GOALKEEPER) return;            // goalkeepers are not carded here
            if (team.active.size() <= MIN_ACTIVE_PLAYERS) return;

            if (roll < pRed) {
                add(minute, MatchEventType.RED_CARD, team, player.id(), null);
                remove(team, player);
            } else if (team.yellowCarded.contains(player.id())) {
                EventScheduler.Draft firstYellow = team.yellowDrafts.get(player.id());
                if (firstYellow != null) firstYellow.pin();         // the second yellow needs its first
                add(minute, MatchEventType.SECOND_YELLOW_CARD, team, player.id(), null);
                remove(team, player);
            } else if (rng.nextDouble() < special(P_VAR_CARD_UPGRADE)) {
                add(minute, MatchEventType.VAR_REVIEW, team, player.id(), data(EventDataKeys.SUBJECT, "CARD"));
                Map<String, Object> upgrade = new LinkedHashMap<>();
                upgrade.put(EventDataKeys.FROM, "YELLOW");
                upgrade.put(EventDataKeys.TO, "RED");
                add(minute, MatchEventType.VAR_CARD_UPGRADED, team, player.id(), upgrade);
                add(minute, MatchEventType.RED_CARD, team, player.id(), null);
                remove(team, player);
            } else {
                team.yellowCarded.add(player.id());
                team.yellowDrafts.put(player.id(), add(minute, MatchEventType.YELLOW_CARD, team, player.id(), null));
            }
        }

        private void injury(int minute, Team team) {
            if (rng.nextDouble() >= special(P_INJURY_PER_TEAM_MINUTE)) return;
            if (team.active.size() <= MIN_ACTIVE_PLAYERS) return;
            Member player = weightedPick(team.outfield(), byRole(1.0, 1.0, 1.0));
            if (player == null) return;
            add(minute, MatchEventType.INJURY, team, player.id(), data(EventDataKeys.LEAVES_PITCH, true));
            remove(team, player);
        }

        private void remove(Team team, Member player) {
            team.active.remove(player);
            team.recompute();
        }

        // ------------------------------------------------------------ player selection

        private Member pickShooter(Team team) {
            return weightedPick(team.outfieldOrAll(), byRoleAndRating(0.7, 2.5, 6.0));
        }

        private Member pickAssist(Team team, Member scorer) {
            List<Member> pool = new ArrayList<>();
            for (Member m : team.outfield())
                if (!m.id().equals(scorer.id())) pool.add(m);
            return weightedPick(pool, byRoleAndRating(1.0, 3.0, 3.0));
        }

        private Member bestOutfielder(Team team) {
            List<Member> pool = team.outfieldOrAll();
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

        private static Map<String, Object> data(String key, Object value) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put(key, value);
            return map;
        }

        /** Records an event of the current half. The minute is the simulation's clock; the scheduler sets the real one. */
        private EventScheduler.Draft add(int minute, MatchEventType type, Team team, Long playerId, Map<String, Object> data) {
            EventScheduler.Draft draft = new EventScheduler.Draft(minute, type, team.side, playerId, data);
            current.add(draft);
            return draft;
        }
    }
}

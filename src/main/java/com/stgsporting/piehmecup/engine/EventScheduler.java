package com.stgsporting.piehmecup.engine;

import com.stgsporting.piehmecup.enums.MatchEventType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Turns the events of one half, in order, into events on the real timeline.
 *
 * Rules: one event per game minute at most; after every event there are at least as many minutes
 * as {@link EventPacing} asks for; the events are spread over the whole half instead of bunching up.
 * If a half is too short for everything, the least important events are dropped first; goals, cards,
 * penalties, injuries and VAR are never dropped.
 */
final class EventScheduler {

    /** An event the simulation produced. {@code logicalMinute} is only the simulation's own clock. */
    static final class Draft {
        private final int logicalMinute;
        private final MatchEventType type;
        private final Side side;
        private final Long playerId;
        private final Map<String, Object> data;
        private boolean pinned;

        Draft(int logicalMinute, MatchEventType type, Side side, Long playerId, Map<String, Object> data) {
            this.logicalMinute = logicalMinute;
            this.type = type;
            this.side = side;
            this.playerId = playerId;
            this.data = data;
        }

        int logicalMinute() { return logicalMinute; }
        MatchEventType type() { return type; }
        Side side() { return side; }
        Long playerId() { return playerId; }
        Map<String, Object> data() { return data; }

        /** Never drop this event (for example the first yellow of a player who later gets a second). */
        void pin() { pinned = true; }

        int priority() { return pinned ? EventPacing.KEEP : EventPacing.dropPriority(type); }
    }

    record Placed(Draft draft, int minute) {}

    /**
     * @param lo           first minute an event may take (after the kick-off or half-time overlay)
     * @param end          the minute of the next lifecycle event (HALF_TIME or FULL_TIME)
     * @param logicalFirst first logical minute of this half, to keep a little of the natural rhythm
     * @param logicalLast  last logical minute of this half
     */
    static List<Placed> place(List<Draft> drafts, int lo, int end, int logicalFirst, int logicalLast,
                              double secondsPerMinute, Random rng) {
        List<Draft> kept = new ArrayList<>(drafts);
        if (kept.isEmpty()) return List.of();

        int capacity = end - lo;
        int budget = (int) Math.floor(EngineTuning.PACING_FILL_RATIO * capacity);

        // 1. Drop the least important events until the required gaps fit comfortably.
        while (sumOfGaps(kept, secondsPerMinute) > budget) {
            int lowest = EventPacing.KEEP;
            for (Draft d : kept) lowest = Math.min(lowest, d.priority());
            if (lowest >= EventPacing.KEEP) break;
            List<Integer> candidates = new ArrayList<>();
            for (int i = 0; i < kept.size(); i++)
                if (kept.get(i).priority() == lowest) candidates.add(i);
            kept.remove((int) candidates.get(rng.nextInt(candidates.size())));
        }

        int n = kept.size();
        int[] gaps = new int[n];
        int total = 0;
        for (int i = 0; i < n; i++) {
            gaps[i] = EventPacing.gapMinutes(kept.get(i).type(), secondsPerMinute);
            total += gaps[i];
        }

        // 2. Only unremovable events are left and they still do not fit: shorten the longest gaps first.
        while (total > capacity) {
            int longest = -1;
            for (int i = 0; i < n; i++)
                if (gaps[i] > 1 && (longest == -1 || gaps[i] > gaps[longest])) longest = i;
            if (longest == -1) break;
            gaps[longest]--;
            total--;
        }

        int[] minutes = new int[n];
        if (total > capacity) {
            // Last resort, unreachable for validated timings: more unremovable events than minutes.
            // Share minutes rather than lose a goal.
            int span = Math.max(1, capacity);
            for (int i = 0; i < n; i++)
                minutes[i] = Math.min(Math.max(lo, end - 1), lo + (int) ((long) i * span / n));
        } else {
            // 3. Spread. Work in "slack space": s = minute - (gaps of all earlier events). Any non-decreasing
            // s keeps every required gap, so the slack can simply be shared out evenly across the half.
            double slackSpan = (end - total) - lo;
            double window = logicalLast - logicalFirst + 1;
            int before = 0;
            for (int i = 0; i < n; i++) {
                double even = (i + 0.5) / n;
                double natural = (kept.get(i).logicalMinute() - logicalFirst + 0.5) / window;
                double mix = (1 - EngineTuning.SPREAD_NATURAL_WEIGHT) * even + EngineTuning.SPREAD_NATURAL_WEIGHT * natural;
                mix = Math.max(0.0, Math.min(1.0, mix));
                minutes[i] = lo + (int) Math.round(mix * slackSpan) + before;
                before += gaps[i];
            }
        }

        List<Placed> placed = new ArrayList<>(n);
        for (int i = 0; i < n; i++) placed.add(new Placed(kept.get(i), minutes[i]));
        return placed;
    }

    private static int sumOfGaps(List<Draft> drafts, double secondsPerMinute) {
        int sum = 0;
        for (Draft d : drafts) sum += EventPacing.gapMinutes(d.type(), secondsPerMinute);
        return sum;
    }

    private EventScheduler() {}
}

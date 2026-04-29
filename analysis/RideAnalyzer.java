package analysis;

import algorithms.BinarySearch;
import algorithms.MergeSort;
import trackpoint.JsonParser;
import trackpoint.TrackPoint;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Entry point for Lab 3.
 *
 * Loads all four day-files, then answers the two analytical questions defined
 * in PROPOSAL.md:
 *
 *   Q1 (Sort):   What were the top-10 steepest climbing segments of the week?
 *   Q2 (Search): Given a UTC time window, which track points fall inside it?
 *
 * Run:
 *   java -cp out analysis.RideAnalyzer
 * Optional CLI args (both must be passed together):
 *   java -cp out analysis.RideAnalyzer "<startUTC>" "<endUTC>"
 *   where the timestamps are ISO-8601, e.g. "2026-03-14T14:30:00Z"
 * If args are omitted, a built-in default window is used.
 */
public final class RideAnalyzer {

    private static final int TOP_N = 10;
    private static final double SEGMENT_LENGTH_M = 50.0;
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    public static void main(String[] args) {
        try {
            List<TrackPoint> all = loadAllDays();
            System.out.printf("Loaded %,d track points across 4 days.%n%n", all.size());

            ClimbSegment topClimb = answerQuestion1Sort(all);
            System.out.println();
            answerQuestion2Search(all, args, topClimb);

        } catch (IOException ioe) {
            System.err.println("Failed to load JSON files: " + ioe.getMessage());
            System.exit(1);
        } catch (RuntimeException re) {
            System.err.println("Analysis failed: " + re.getMessage());
            re.printStackTrace(System.err);
            System.exit(2);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Loading                                                            */
    /* ------------------------------------------------------------------ */

    private static List<TrackPoint> loadAllDays() throws IOException {
        List<TrackPoint> combined = new ArrayList<>(250_000);
        for (int day = 1; day <= 4; day++) {
            Path p = Path.of("day" + day + ".json");
            List<TrackPoint> dayPoints = JsonParser.parseDayFile(p, day);
            System.out.printf("  day%d: %,d records%n", day, dayPoints.size());
            combined.addAll(dayPoints);
        }
        return combined;
    }

    /* ------------------------------------------------------------------ */
    /*  Question 1 — Sort: top-10 steepest climbing segments               */
    /* ------------------------------------------------------------------ */

    /**
     * A computed "segment" between two consecutive track points within a single
     * day. Captures the gradient (vertical / horizontal) so we can rank.
     */
    static final class ClimbSegment {
        final TrackPoint start;
        final TrackPoint end;
        final double horizontalMeters;
        final double verticalMeters;
        final double gradientPercent;

        ClimbSegment(TrackPoint start, TrackPoint end) {
            this.start = start;
            this.end = end;
            this.horizontalMeters = end.distanceMeters - start.distanceMeters;
            this.verticalMeters = end.altitudeMeters - start.altitudeMeters;
            this.gradientPercent = (verticalMeters / horizontalMeters) * 100.0;
        }
    }

    private static ClimbSegment answerQuestion1Sort(List<TrackPoint> all) {
        System.out.println("=== Q1 (Sort) -- Top " + TOP_N + " steepest climbing segments of the week ===");

        List<ClimbSegment> climbs = buildClimbSegments(all);
        System.out.printf("  Built %,d non-overlapping climbing segments (positive gradient, ~%.0fm long).%n",
                          climbs.size(), SEGMENT_LENGTH_M);

        ClimbSegment[] arr = climbs.toArray(new ClimbSegment[0]);

        long t0 = System.nanoTime();
        MergeSort.sort(arr, Comparator.comparingDouble((ClimbSegment c) -> c.gradientPercent).reversed());
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.printf("  MergeSort on %,d segments: %d ms.%n%n", arr.length, elapsedMs);

        System.out.printf("  %-4s %-22s %-9s %-9s %-9s %-12s %-12s%n",
                          "rank", "UTC time (segment end)", "grade%", "rise(m)", "run(m)", "lat", "lon");
        int show = Math.min(TOP_N, arr.length);
        for (int i = 0; i < show; i++) {
            ClimbSegment c = arr[i];
            System.out.printf("  %-4d %-22s %-9.2f %-9.2f %-9.2f %-12.6f %-12.6f%n",
                              i + 1,
                              utcString(c.end.unixEpochSeconds()),
                              c.gradientPercent,
                              c.verticalMeters,
                              c.horizontalMeters,
                              c.end.latitude,
                              c.end.longitude);
        }
        return show > 0 ? arr[0] : null;
    }

    /**
     * Build non-overlapping ~SEGMENT_LENGTH_M segments by walking forward
     * through the records of each day. A two-pointer scan: the outer pointer
     * `i` marks the start of a segment, the inner pointer `j` advances until
     * cumulative distance from `i` first reaches SEGMENT_LENGTH_M (or the day
     * ends). The next segment then starts at `j`. Total work is O(N) because
     * each record is visited at most twice (once as `j`, once as `i`).
     *
     * Aggregating over ~50m smooths out single-second GPS altitude jitter
     * (~±2m typical), so a 5% computed gradient corresponds to a real climb
     * rather than barometric noise.
     */
    private static List<ClimbSegment> buildClimbSegments(List<TrackPoint> all) {
        List<ClimbSegment> out = new ArrayList<>(all.size() / 8);
        int n = all.size();
        int i = 0;
        while (i < n - 1) {
            TrackPoint start = all.get(i);
            int j = i + 1;
            while (j < n) {
                TrackPoint here = all.get(j);
                if (here.sourceDay != start.sourceDay) break;
                if (here.distanceMeters - start.distanceMeters >= SEGMENT_LENGTH_M) break;
                j++;
            }
            if (j < n && all.get(j).sourceDay == start.sourceDay) {
                TrackPoint end = all.get(j);
                if (end.altitudeMeters > start.altitudeMeters) {
                    out.add(new ClimbSegment(start, end));
                }
                i = j;
            } else {
                i = j;
            }
        }
        return out;
    }

    /* ------------------------------------------------------------------ */
    /*  Question 2 — Search: track points within a UTC time window         */
    /* ------------------------------------------------------------------ */

    private static void answerQuestion2Search(List<TrackPoint> all, String[] args, ClimbSegment topClimb) {
        System.out.println("=== Q2 (Search) -- Track points inside a UTC time window ===");

        TrackPoint[] arr = all.toArray(new TrackPoint[0]);
        Comparator<TrackPoint> byTimestamp = Comparator.comparingLong(p -> p.garminTimestamp);

        long t0 = System.nanoTime();
        MergeSort.sort(arr, byTimestamp);
        long sortMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.printf("  MergeSort on %,d records by timestamp: %d ms.%n", arr.length, sortMs);

        long startUnix, endUnix;
        if (args.length == 2) {
            try {
                startUnix = Instant.parse(args[0]).getEpochSecond();
                endUnix   = Instant.parse(args[1]).getEpochSecond();
            } catch (RuntimeException re) {
                System.err.println("  Invalid CLI args. Expected ISO-8601 like 2026-03-14T14:30:00Z");
                return;
            }
        } else if (topClimb != null) {
            long climbEnd = topClimb.end.unixEpochSeconds();
            startUnix = climbEnd - 60;
            endUnix   = climbEnd + 60;
            System.out.println("  No CLI args supplied; defaulting to a 2-minute window around the #1 climb from Q1.");
        } else {
            long mid = arr[arr.length / 2].unixEpochSeconds();
            startUnix = mid;
            endUnix   = mid + 5 * 60;
            System.out.println("  No CLI args and no Q1 result; using midpoint-of-week fallback window.");
        }
        System.out.printf("  Window: %s ... %s%n", utcString(startUnix), utcString(endUnix));

        TrackPoint startKey = sentinel(startUnix - TrackPoint.GARMIN_TO_UNIX_OFFSET);
        TrackPoint endKey   = sentinel(endUnix   - TrackPoint.GARMIN_TO_UNIX_OFFSET);

        long t1 = System.nanoTime();
        int lo = BinarySearch.lowerBound(arr, startKey, byTimestamp);
        int hi = BinarySearch.upperBound(arr, endKey,   byTimestamp);
        long searchUs = (System.nanoTime() - t1) / 1_000;

        int count = Math.max(0, hi - lo);
        System.out.printf("  BinarySearch (lower+upper bound): %d matches in %d us.%n%n", count, searchUs);

        if (count == 0) {
            System.out.println("  No track points inside that window.");
            return;
        }

        int show = Math.min(10, count);
        System.out.printf("  First %d matches (of %d):%n", show, count);
        System.out.printf("  %-4s %-22s %-9s %-9s %-9s %-9s %-12s %-12s%n",
                          "#", "UTC time", "speed(m/s)", "speed(kph)", "alt(m)", "hr", "lat", "lon");
        for (int i = lo; i < lo + show; i++) {
            TrackPoint p = arr[i];
            System.out.printf("  %-4d %-22s %-9.3f %-9.2f %-9.1f %-9d %-12.6f %-12.6f%n",
                              i - lo + 1,
                              utcString(p.unixEpochSeconds()),
                              p.speedMs,
                              p.speedKph(),
                              p.altitudeMeters,
                              p.heartRate,
                              p.latitude,
                              p.longitude);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Helpers                                                            */
    /* ------------------------------------------------------------------ */

    private static TrackPoint sentinel(long garminTimestamp) {
        return new TrackPoint(garminTimestamp, 0, 0, 0, 0, 0, 0, 0, 0, 0, new int[0][], 0);
    }

    private static String utcString(long unixSeconds) {
        return ISO.format(Instant.ofEpochSecond(unixSeconds).atOffset(ZoneOffset.UTC));
    }
}
